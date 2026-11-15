package com.ecol.paymentService.service;

import com.ecol.paymentService.mapper.PaymentMapper;
import com.ecol.paymentService.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class PaymentService {
 private final PaymentRepository paymentRepository;
 private final PaymentMapper paymentMapper;
}
