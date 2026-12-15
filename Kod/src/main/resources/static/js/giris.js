// Çıkış ekranı: 3 saniye geri sayar, sonra giriş formunu açar.
document.addEventListener('DOMContentLoaded', function () {
    var cikisAlani = document.getElementById('cikisGecisAlani');
    var formAlani = document.getElementById('girisFormAlani');
    if (!cikisAlani || !formAlani) return;

    var sayacEl = document.getElementById('cikisSayac');
    var hemenBtn = document.getElementById('hemenGirisBtn');
    var kalan = 3;
    var gecildi = false;

    function girisFormunaGec() {
        if (gecildi) return;
        gecildi = true;
        clearInterval(timer);
        cikisAlani.classList.add('h-panel-leave');
        setTimeout(function () {
            cikisAlani.classList.add('d-none');
            formAlani.classList.remove('d-none');
            formAlani.classList.add('h-panel-enter');
            if (window.history && window.history.replaceState) {
                window.history.replaceState(null, '', window.location.pathname);
            }
            var eposta = document.getElementById('eposta');
            if (eposta) eposta.focus();
        }, 260);
    }

    var timer = setInterval(function () {
        kalan--;
        if (kalan > 0) {
            if (sayacEl) sayacEl.textContent = String(kalan);
        } else {
            if (sayacEl) sayacEl.textContent = '0';
            girisFormunaGec();
        }
    }, 1000);

    if (hemenBtn) {
        hemenBtn.addEventListener('click', function (e) {
            e.preventDefault();
            girisFormunaGec();
        });
    }
});
