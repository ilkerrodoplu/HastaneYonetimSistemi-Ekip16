package com.yazilimmimarisi.hastaneyonetimsistemi.service;

import com.yazilimmimarisi.hastaneyonetimsistemi.enums.GonderimDurumu;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * Tüm e-postalar buradan gider: transaction varsa commit'ten sonra, ayrı bir iş parçacığında.
 * <ul>
 *   <li>SMTP hatası çağıranın değişikliğini geri almaz; sonuç HATA olarak bildirilir.</li>
 *   <li>Yavaş SMTP transaction'ı uzatmaz. Havuz boyutu 1 olduğu için bu, diğer isteklerin beklememesi demektir.</li>
 *   <li>Değişiklik geri alınırsa e-posta hiç gitmez.</li>
 *   <li>Commit sonrası aynı iş parçacığında veritabanına yazılamaz (tek bağlantı henüz bırakılmamıştır);
 *       {@code sonuc} bu yüzden ayrı iş parçacığında ve kendi transaction'ında çalışmalıdır.</li>
 * </ul>
 * SMTP ayarlanmamışsa e-posta gönderilmez, sonuç HATA olur.
 */
@Slf4j
@Component
public class EpostaIletici {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final Executor executor;
    private final String gonderen;
    private final boolean smtpAyarli;

    public EpostaIletici(ObjectProvider<JavaMailSender> mailSender,
                         @Qualifier("applicationTaskExecutor") Executor executor,
                         @Value("${spring.mail.username:}") String gonderen,
                         @Value("${spring.mail.host:}") String sunucu) {
        this.mailSender = mailSender;
        this.executor = executor;
        this.gonderen = gonderen.isBlank() ? "noreply@hastane.local" : gonderen;
        this.smtpAyarli = !sunucu.isBlank();
    }

    /** {@code sonuc}, gönderimden sonra arka plandaki iş parçacığında çağrılır. */
    public void commitSonrasiGonder(String alici, String konu, String metin, Consumer<GonderimDurumu> sonuc) {
        SimpleMailMessage eposta = new SimpleMailMessage();
        eposta.setFrom(gonderen);
        eposta.setTo(alici);
        eposta.setSubject(konu);
        eposta.setText(metin);
        Runnable is = () -> executor.execute(() -> sonuc.accept(ilet(eposta)));
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    is.run();
                }
            });
        } else {
            is.run();
        }
    }

    private GonderimDurumu ilet(SimpleMailMessage eposta) {
        JavaMailSender gonderici = mailSender.getIfAvailable();
        if (gonderici == null || !smtpAyarli) {
            log.warn("SMTP ayarlı değil (SPRING_MAIL_HOST); e-posta gönderilmedi.");
            return GonderimDurumu.HATA;
        }
        try {
            gonderici.send(eposta);
            return GonderimDurumu.GONDERILDI;
        } catch (MailException e) {
            log.warn("E-posta gönderilemedi: {}", e.getMessage());
            return GonderimDurumu.HATA;
        }
    }
}
