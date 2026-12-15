package com.yazilimmimarisi.hastaneyonetimsistemi.controller;

import com.yazilimmimarisi.hastaneyonetimsistemi.security.GirisKorumasi;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.BildirimServisi;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.SifreServisi;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Locale;

/** Giriş, ana sayfa, şifremi unuttum ve şifre değiştirme. Giriş POST'unu ve çıkışı Spring Security karşılar. */
@Controller
public class GirisController {

    private final SifreServisi sifreServisi;
    private final GirisKorumasi korumasi;
    private final BildirimServisi bildirimServisi;

    public GirisController(SifreServisi sifreServisi, GirisKorumasi korumasi, BildirimServisi bildirimServisi) {
        this.sifreServisi = sifreServisi;
        this.korumasi = korumasi;
        this.bildirimServisi = bildirimServisi;
    }

    @GetMapping("/giris")
    public String giris(Authentication oturum) {
        return girisYapilmis(oturum) ? "redirect:/" : "giris";
    }

    @GetMapping("/")
    public String anasayfa(Authentication oturum, Model model) {
        List<String> roller = rolleriOku(oturum);
        String rol = anaRol(roller);
        if (rol != null) {
            return "redirect:/" + rol.toLowerCase(Locale.ROOT);
        }
        model.addAttribute("eposta", oturum.getName());
        model.addAttribute("roller", roller);
        return "anasayfa";
    }

    @GetMapping("/sifremi-unuttum")
    public String sifremiUnuttumFormu() {
        return "sifremi-unuttum";
    }

    /** Hesap olsun olmasın aynı yere gider; hangi e-postaların kayıtlı olduğu öğrenilemez. */
    @PostMapping("/sifremi-unuttum")
    public String sifremiUnuttum(@RequestParam String eposta, HttpServletRequest istek) {
        String ipAnahtar = GirisKorumasi.IP_SIFRE + istek.getRemoteAddr();
        if (!korumasi.ipKilitli(ipAnahtar)) {
            korumasi.ipSay(ipAnahtar);
            sifreServisi.dogrulamaKoduGonder(eposta);
        }
        return "redirect:/sifre-degistir?kod";
    }

    @GetMapping("/sifre-degistir")
    public String sifreDegistirFormu(@RequestParam(required = false) String gecici,
                                     @RequestParam(required = false) String kod,
                                     Authentication oturum, Model model) {
        oturumBilgisiEkle(oturum, model);
        if (gecici != null) {
            model.addAttribute("kip", "gecici");
        } else if (kod != null) {
            model.addAttribute("kip", "kod");
        }
        return "sifre-degistir";
    }

    @PostMapping("/sifre-degistir")
    public String sifreDegistir(@RequestParam(required = false) String eposta,
                                @RequestParam(required = false) String mevcutSifre,
                                @RequestParam(required = false) String yeniSifre,
                                @RequestParam(required = false) String yeniSifreTekrar,
                                @RequestParam(required = false) String kip,
                                Authentication oturum, HttpServletRequest istek,
                                Model model, RedirectAttributes yonlendirme) {
        boolean girisli = girisYapilmis(oturum);
        String hedefEposta = girisli ? oturum.getName() : eposta;
        String ipAnahtar = GirisKorumasi.IP_SIFRE + istek.getRemoteAddr();
        List<String> hatalar;
        if (!girisli && korumasi.ipKilitli(ipAnahtar)) {
            hatalar = List.of("Çok fazla deneme yapıldı. 15 dakika sonra yeniden deneyin.");
        } else {
            HttpSession session = girisli ? istek.getSession(false) : null;
            String haricOturumId = session != null ? session.getId() : null;
            hatalar = sifreServisi.sifreDegistir(hedefEposta, mevcutSifre, yeniSifre, yeniSifreTekrar, haricOturumId);
            if (!girisli && !hatalar.isEmpty()) {
                korumasi.ipSay(ipAnahtar);
            }
        }
        if (hatalar.isEmpty()) {
            if (girisli) {
                yonlendirme.addFlashAttribute("basari", "Şifreniz başarıyla güncellendi.");
                return "redirect:" + rolAnasayfasi(rolleriOku(oturum));
            }
            return "redirect:/giris?sifreDegisti";
        }
        oturumBilgisiEkle(oturum, model);
        model.addAttribute("hatalar", hatalar);
        model.addAttribute("eposta", hedefEposta);
        if ("gecici".equals(kip) || "kod".equals(kip)) {
            model.addAttribute("kip", kip);
        }
        return "sifre-degistir";
    }

    private static boolean girisYapilmis(Authentication oturum) {
        return oturum != null && oturum.isAuthenticated() && !(oturum instanceof AnonymousAuthenticationToken);
    }

    private static List<String> rolleriOku(Authentication oturum) {
        return oturum.getAuthorities().stream()
                .map(y -> y.getAuthority())
                .filter(y -> y.startsWith("ROLE_")) // Spring Security 7 ayrıca FACTOR_PASSWORD ekler
                .map(y -> y.substring("ROLE_".length())).toList();
    }

    private static String anaRol(List<String> roller) {
        for (String rol : List.of("HASTA", "DOKTOR", "PERSONEL", "ADMIN")) {
            if (roller.contains(rol)) {
                return rol;
            }
        }
        return null;
    }

    private static String rolAnasayfasi(List<String> roller) {
        String rol = anaRol(roller);
        return rol == null ? "/" : "/" + rol.toLowerCase(Locale.ROOT);
    }

    private void oturumBilgisiEkle(Authentication oturum, Model model) {
        boolean girisli = girisYapilmis(oturum);
        model.addAttribute("oturumAcik", girisli);
        if (girisli) {
            List<String> roller = rolleriOku(oturum);
            String rol = anaRol(roller);
            model.addAttribute("oturumEposta", oturum.getName());
            model.addAttribute("oturumRol", rol);
            model.addAttribute("superAdmin", roller.contains("SUPER_ADMIN"));
            model.addAttribute("geriAdresi", rolAnasayfasi(roller));
            if ("HASTA".equals(rol)) {
                model.addAttribute("okunmamisBildirim", bildirimServisi.okunmamisSayisiEpostayla(oturum.getName()));
            }
        }
    }
}
