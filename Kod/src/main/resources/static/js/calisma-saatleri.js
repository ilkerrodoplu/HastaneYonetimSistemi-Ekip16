// Haftalık / belirli tarih seçimi ve hazır saat düğmeleri.
document.addEventListener('DOMContentLoaded', function () {
    var modH = document.getElementById('modHaftalik');
    var modT = document.getElementById('modTarih');
    var alanGun = document.getElementById('alanGun');
    var alanTarih = document.getElementById('alanTarih');
    var gun = document.getElementById('gun');
    var tarih = document.getElementById('tarih');
    var bas = document.getElementById('baslangicSaati');
    var bit = document.getElementById('bitisSaati');

    if (!modH || !modT || !gun || !tarih) return;

    modH.addEventListener('click', function () {
        modH.classList.add('active');
        modT.classList.remove('active');
        alanGun.classList.remove('d-none');
        alanTarih.classList.add('d-none');
        gun.disabled = false;
        gun.required = true;
        tarih.disabled = true;
        tarih.required = false;
        tarih.value = '';
    });

    modT.addEventListener('click', function () {
        modT.classList.add('active');
        modH.classList.remove('active');
        alanTarih.classList.remove('d-none');
        alanGun.classList.add('d-none');
        tarih.disabled = false;
        tarih.required = true;
        gun.disabled = true;
        gun.required = false;
        gun.value = '';
    });

    document.querySelectorAll('[data-preset-bas]').forEach(function (btn) {
        btn.addEventListener('click', function () {
            bas.value = btn.getAttribute('data-preset-bas');
            bit.value = btn.getAttribute('data-preset-bit');
        });
    });
});
