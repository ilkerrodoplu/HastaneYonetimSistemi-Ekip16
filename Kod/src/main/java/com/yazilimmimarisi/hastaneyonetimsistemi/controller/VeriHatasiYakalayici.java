package com.yazilimmimarisi.hastaneyonetimsistemi.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.io.IOException;

/**
 * IslemSonucu'ndan geçmeyen formlarda (kayıt, hesap ekleme) aynı bilgi aynı anda iki kez kaydedilirse benzersizlik
 * kısıtı devreye girer: 500 yerine 409 sayfası (templates/error/409.html).
 */
@Slf4j
@ControllerAdvice
public class VeriHatasiYakalayici {

    @ExceptionHandler(DataIntegrityViolationException.class)
    public void butunlukHatasi(DataIntegrityViolationException e, HttpServletRequest istek, HttpServletResponse yanit)
            throws IOException {
        log.warn("Veri kısıtı ihlali ({}): {}", istek.getServletPath(), e.getMostSpecificCause().getMessage());
        yanit.sendError(HttpServletResponse.SC_CONFLICT);
    }
}
