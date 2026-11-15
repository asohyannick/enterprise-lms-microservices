package com.ecol.notificationService.service.emailContentService;

import com.ecol.notificationService.dto.authNotificationEvent.AuthNotificationEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Year;
import java.util.Map;
import java.util.Optional;

/**
 * Subject + HTML for each event type (Learning Ladder School Management System).
 * Inline-styled, table-based HTML so it renders consistently in Gmail, Outlook, Apple Mail and mobile clients.
 * Returning Optional.empty() means "do not email this event".
 */
@Service
public class EmailContentService {

    public record RenderedEmail(String subject, String html) {}

    // ── Brand palette ──────────────────────────────────────
    private static final String PRIMARY = "#1e40af";
    private static final String PRIMARY_DARK = "#1e3a8a";
    private static final String ACCENT = "#f59e0b";
    private static final String TEXT = "#1f2937";
    private static final String MUTED = "#6b7280";
    private static final String BORDER = "#e5e7eb";
    private static final String PAGE_BG = "#f3f4f6";
    private static final String FONT = "'Segoe UI',Roboto,Helvetica,Arial,sans-serif";

    private final String frontendUrl;
    private final String appName;

    public EmailContentService(
            @Value("${app.frontend-url}")
            String frontendUrl,
            @Value("${app.name}")
            String appName
    ) {
        this.frontendUrl = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
        this.appName = appName;
    }

    public Optional<RenderedEmail> render(AuthNotificationEvent event) {
        Map<String, String> data = event.data() == null ? Map.of() : event.data();
        String name = esc(event.firstName() == null || event.firstName().isBlank() ? "there" : event.firstName());
        String expires = esc(data.getOrDefault("expiresInMinutes", ""));
        String reason = esc(data.getOrDefault("reason", "No reason provided"));
        String greeting = p("Hello <strong>" + name + "</strong>,");

        return switch (event.type()) {
            case OTP_REQUESTED -> Optional.of(build(
                    "Your verification code",
                    "Your " + appName + " verification code is inside.",
                    "Verify your email address",
                    greeting
                            + p("Use the code below to verify your email address and finish setting up your account. "
                            + "It expires in <strong>" + expires + " minutes</strong>.")
                            + otpBox(esc(data.getOrDefault("otpCode", "")))
                            + small("If you didn't create an account, you can safely ignore this email.")));

            case EMAIL_VERIFIED -> Optional.of(build(
                    "Welcome to " + appName + " - your account is verified",
                    "Your email is verified. You're ready to log in.",
                    "Welcome aboard!",
                    greeting
                            + p("Your email address has been verified and your " + esc(appName)
                            + " account is ready. You can now log in and start exploring.")
                            + button(frontendUrl + "/login", "Log in to your account")));

            case MAGIC_LINK_REQUESTED -> Optional.of(build(
                    "Your sign-in link",
                    "Use this one-time link to sign in.",
                    "Sign in to your account",
                    greeting
                            + p("Click the button below to sign in. The link expires in <strong>" + expires
                            + " minutes</strong> and can only be used once.")
                            + button(link("/auth/magic-link", data.get("token")), "Sign in")
                            + fallbackLink(link("/auth/magic-link", data.get("token")))
                            + small("If you didn't request this, you can safely ignore this email.")));

            case PASSWORD_RESET_REQUESTED -> Optional.of(build(
                    "Reset your password",
                    "We received a request to reset your password.",
                    "Reset your password",
                    greeting
                            + p("We received a request to reset the password on your account. "
                            + "This link expires in <strong>" + expires + " minutes</strong>.")
                            + button(link("/reset-password", data.get("token")), "Reset password")
                            + fallbackLink(link("/reset-password", data.get("token")))
                            + small("If you didn't request this, you can safely ignore this email. Your password will not change.")));

            case PASSWORD_CHANGED -> Optional.of(build(
                    "Your password was changed",
                    "The password on your account was just changed.",
                    "Password changed",
                    greeting
                            + p("The password on your account was just changed.")
                            + notice("Wasn't you?", "Reset your password immediately and contact support.", "#dc2626", "#fef2f2")));

            case ACCOUNT_BLOCKED -> Optional.of(build(
                    "Your account has been blocked",
                    "Your account has been blocked by an administrator.",
                    "Account blocked",
                    greeting
                            + p("Your account has been blocked by an administrator.")
                            + notice("Reason", reason, "#dc2626", "#fef2f2")
                            + small("If you believe this is a mistake, please contact your school administrator.")));

            case ACCOUNT_UNBLOCKED -> Optional.of(build(
                    "Your account has been restored",
                    "Your account is active again.",
                    "Account restored",
                    greeting
                            + p("Good news - your account has been unblocked and you can log in again.")
                            + notice("Note", reason, "#16a34a", "#f0fdf4")
                            + button(frontendUrl + "/login", "Log in")));

            case ACCOUNT_DELETED -> Optional.of(build(
                    "Your account has been deleted",
                    "Your account has been deleted.",
                    "Account deleted",
                    greeting
                            + p("Your account has been deleted and you can no longer sign in.")
                            + small("If you think this was a mistake, please contact your school administrator.")));

            case ACCOUNT_LOCKED -> Optional.of(build(
                    "Your account was temporarily locked",
                    "Too many failed login attempts were detected.",
                    "Account temporarily locked",
                    greeting
                            + p("We locked your account after too many failed login attempts.")
                            + notice("Unlocks automatically at",
                            esc(data.getOrDefault("lockedUntil", "later")) + " (UTC)", "#d97706", "#fffbeb")
                            + small("If this wasn't you, reset your password once your account unlocks.")));

            // Frequent events: tracked in the topic, but no email by default
            case LOGIN_SUCCESS, LOGIN_FAILED -> Optional.empty();
        };
    }

    // ── helpers ────────────────────────────────────────────
    private String link(String path, String token) {
        return frontendUrl + path + "?token=" + URLEncoder.encode(token == null ? "" : token, StandardCharsets.UTF_8);
    }

    private String esc(String s) {
        return HtmlUtils.htmlEscape(s == null ? "" : s);
    }

    /** Paragraph. Callers pass already-safe HTML. */
    private String p(String html) {
        return "<p style=\"margin:0 0 16px;font-size:16px;line-height:26px;color:" + TEXT + ";\">" + html + "</p>";
    }

    private String small(String html) {
        return "<p style=\"margin:24px 0 0;font-size:13px;line-height:20px;color:" + MUTED + ";\">" + html + "</p>";
    }

    /** Big, easy-to-copy verification code. */
    private String otpBox(String otp) {
        return "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"margin:24px 0;\">"
                + "<tr><td align=\"center\" style=\"background:#eff6ff;border:2px dashed #93c5fd;border-radius:10px;padding:20px 12px;\">"
                + "<div style=\"font-size:12px;letter-spacing:2px;text-transform:uppercase;color:" + MUTED + ";margin-bottom:8px;\">Verification code</div>"
                + "<div style=\"font-family:'Courier New',Courier,monospace;font-size:36px;font-weight:bold;letter-spacing:10px;color:" + PRIMARY_DARK + ";\">"
                + otp + "</div>"
                + "</td></tr></table>";
    }

    /** Bulletproof button (works in Outlook thanks to the table + padded cell). */
    private String button(String url, String label) {
        return "<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"margin:28px 0;\">"
                + "<tr><td align=\"center\" bgcolor=\"" + PRIMARY + "\" style=\"border-radius:8px;\">"
                + "<a href=\"" + esc(url) + "\" target=\"_blank\" style=\"display:inline-block;padding:14px 32px;"
                + "font-family:" + FONT + ";font-size:16px;font-weight:bold;color:#ffffff;text-decoration:none;border-radius:8px;\">"
                + esc(label) + "</a></td></tr></table>";
    }

    /** Plain-text link shown under buttons for clients that block them. */
    private String fallbackLink(String url) {
        return "<p style=\"margin:0;font-size:12px;line-height:18px;color:" + MUTED + ";word-break:break-all;\">"
                + "Button not working? Copy and paste this link into your browser:<br>"
                + "<a href=\"" + esc(url) + "\" style=\"color:" + PRIMARY + ";\">" + esc(url) + "</a></p>";
    }

    /** Highlighted callout box with a coloured left border. */
    private String notice(String title, String htmlBody, String borderColor, String bgColor) {
        return "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"margin:8px 0 16px;\">"
                + "<tr><td style=\"background:" + bgColor + ";border-left:4px solid " + borderColor
                + ";border-radius:6px;padding:14px 16px;\">"
                + "<div style=\"font-size:13px;font-weight:bold;text-transform:uppercase;letter-spacing:1px;color:" + borderColor + ";margin-bottom:4px;\">"
                + esc(title) + "</div>"
                + "<div style=\"font-size:15px;line-height:22px;color:" + TEXT + ";\">" + htmlBody + "</div>"
                + "</td></tr></table>";
    }

    private RenderedEmail build(String subject, String preheader, String heading, String body) {
        String brand = esc(appName);
        String html = "<!DOCTYPE html>"
                + "<html lang=\"en\" xmlns=\"http://www.w3.org/1999/xhtml\"><head>"
                + "<meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<meta name=\"x-apple-disable-message-reformatting\">"
                + "<title>" + esc(subject) + "</title>"
                + "<style>@media only screen and (max-width:600px){"
                + ".container{width:100%!important}.content{padding:24px 20px!important}}</style>"
                + "</head>"
                + "<body style=\"margin:0;padding:0;background:" + PAGE_BG + ";font-family:" + FONT + ";color:" + TEXT + ";\">"

                // hidden preheader (inbox preview text)
                + "<div style=\"display:none;max-height:0;overflow:hidden;opacity:0;font-size:1px;line-height:1px;color:" + PAGE_BG + ";\">"
                + esc(preheader) + "</div>"

                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" bgcolor=\"" + PAGE_BG + "\">"
                + "<tr><td align=\"center\" style=\"padding:32px 12px;\">"

                + "<table role=\"presentation\" class=\"container\" width=\"560\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" "
                + "style=\"width:560px;max-width:560px;background:#ffffff;border-radius:12px;overflow:hidden;border:1px solid " + BORDER + ";\">"

                // header
                + "<tr><td align=\"center\" bgcolor=\"" + PRIMARY + "\" style=\"padding:28px 24px;\">"
                + "<div style=\"font-size:26px;font-weight:bold;letter-spacing:0.5px;color:#ffffff;\">" + brand + "</div>"
                + "<div style=\"font-size:12px;letter-spacing:2px;text-transform:uppercase;color:#bfdbfe;margin-top:4px;\">School Management System</div>"
                + "</td></tr>"
                + "<tr><td height=\"4\" bgcolor=\"" + ACCENT + "\" style=\"font-size:0;line-height:0;\">&nbsp;</td></tr>"

                // body
                + "<tr><td class=\"content\" style=\"padding:36px 40px;\">"
                + "<h1 style=\"margin:0 0 20px;font-size:22px;line-height:30px;color:" + PRIMARY_DARK + ";\">" + esc(heading) + "</h1>"
                + body
                + "</td></tr>"

                // footer
                + "<tr><td style=\"padding:24px 40px;background:#f9fafb;border-top:1px solid " + BORDER + ";\" align=\"center\">"
                + "<p style=\"margin:0 0 6px;font-size:12px;line-height:18px;color:" + MUTED + ";\">"
                + "This is an automated message from " + brand + ". Please do not reply to this email.</p>"
                + "<p style=\"margin:0;font-size:12px;line-height:18px;color:#9ca3af;\">"
                + "&copy; " + Year.now() + " " + brand + ". All rights reserved.</p>"
                + "</td></tr>"

                + "</table></td></tr></table></body></html>";
        return new RenderedEmail(subject, html);
    }
}