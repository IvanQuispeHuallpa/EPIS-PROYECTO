package com.upt.sistema.shared.security;

import jakarta.servlet.http.HttpSession;
import java.util.Random;
import org.springframework.stereotype.Service;

@Service
// ponytail: simple addition captcha, no external deps. Upgrade to reCAPTCHA v3 if bot attacks appear.
public class CaptchaService {

    private final Random random = new Random();

    public String generar(HttpSession session) {
        int a = random.nextInt(10) + 1;
        int b = random.nextInt(10) + 1;
        session.setAttribute("captchaAnswer", a + b);
        return a + " + " + b;
    }

    public boolean verificar(String respuesta, HttpSession session) {
        Object esperado = session.getAttribute("captchaAnswer");
        session.removeAttribute("captchaAnswer");
        if (esperado == null || respuesta == null) return false;
        try {
            return Integer.parseInt(respuesta.trim()) == (int) esperado;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
