package com.ecol.authService.config.securityConfig.firebaseTokenVerifier;

import com.ecol.authService.exception.apiException.ApiException;
import com.ecol.authService.exception.badRequestException.BadRequestException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class FirebaseTokenVerifier {
    public FirebaseToken verify(String idToken) {
        try {
            return FirebaseAuth.getInstance().verifyIdToken(idToken, true);
        } catch (FirebaseAuthException | IllegalArgumentException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid Google sign-in");
        }
    }
}