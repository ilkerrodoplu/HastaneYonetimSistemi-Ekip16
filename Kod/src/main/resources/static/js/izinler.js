// Saatlik / tam gün izin seçimi; tam günü başlangıç ve bitiş alanlarına çevirir.
document.addEventListener('DOMContentLoaded', function () {
    var btnSaatlik = document.getElementById('btnSaatlik');
    var btnTamGun = document.getElementById('btnTamGun');
    var tamGunAlani = document.getElementById('tamGunAlani');
    var saatlikAlani = document.getElementById('saatlikAlani');
    var tgBas = document.getElementById('tgBas');
    var tgBit = document.getElementById('tgBit');
    var bas = document.getElementById('baslangic');
    var bit = document.getElementById('bitis');
    if (!btnSaatlik || !btnTamGun || !bas || !bit) return;
    var tamGun = false;

    function nextDayIso(isoDate) {
        var p = isoDate.split('-');
        var d = new Date(Number(p[0]), Number(p[1]) - 1, Number(p[2]));
        d.setDate(d.getDate() + 1);
        var m = String(d.getMonth() + 1).padStart(2, '0');
        var day = String(d.getDate()).padStart(2, '0');
        return d.getFullYear() + '-' + m + '-' + day;
    }

    function syncTamGun() {
        if (!tamGun || !tgBas.value) return;
        var endDate = tgBit.value && tgBit.value >= tgBas.value ? tgBit.value : tgBas.value;
        tgBit.value = endDate;
        bas.value = tgBas.value + 'T00:00';
        bit.value = nextDayIso(endDate) + 'T00:00';
    }

    btnSaatlik.addEventListener('click', function () {
        tamGun = false;
        btnSaatlik.classList.add('active');
        btnTamGun.classList.remove('active');
        tamGunAlani.classList.add('d-none');
        saatlikAlani.classList.remove('d-none');
        tgBas.required = false;
        bas.required = true;
        bit.required = true;
    });

    btnTamGun.addEventListener('click', function () {
        tamGun = true;
        btnTamGun.classList.add('active');
        btnSaatlik.classList.remove('active');
        saatlikAlani.classList.add('d-none');
        tamGunAlani.classList.remove('d-none');
        // Gizli datetime-local alanları required kalırsa tarayıcı odaklanamadığı için gönderimi sessizce engeller
        bas.required = false;
        bit.required = false;
        tgBas.required = true;
        syncTamGun();
    });

    tgBas.addEventListener('change', syncTamGun);
    tgBit.addEventListener('change', syncTamGun);
    document.getElementById('izinFormu').addEventListener('submit', syncTamGun);
});
