"""Membuka aplikasi di emulator, menelusuri layarnya, dan menyimpan tangkapan layar."""
import io, os, re, struct, subprocess, sys, time, zipfile, zlib

PKG = "com.bangzvl.pasangtema"
OUT = "layar"
os.makedirs(OUT, exist_ok=True)


def adb(*a, binary=False):
    r = subprocess.run(["adb", *a], capture_output=True, timeout=90)
    return r.stdout if binary else (r.stdout + r.stderr).decode(errors="replace")


def alive(step):
    if not adb("shell", "pidof", PKG).strip():
        print(adb("logcat", "-d", "-b", "crash"))
        sys.exit(f"Aplikasi mati di langkah: {step}")


def shot(name):
    alive(name)
    open(f"{OUT}/{name}.png", "wb").write(adb("exec-out", "screencap", "-p", binary=True))


def nodes():
    for _ in range(4):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        xml = adb("shell", "cat", "/sdcard/ui.xml")
        if "<node" in xml:
            return re.findall(r'<node[^>]*?text="([^"]*)"[^>]*?content-desc="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml)
        time.sleep(1)
    return []


def tap(label, last=False):
    for _ in range(4):
        hit = [n for n in nodes() if label in (n[0], n[1])]
        if hit:
            _, _, a, b, c, d = hit[-1 if last else 0]
            adb("shell", "input", "tap", str((int(a) + int(c)) // 2), str((int(b) + int(d)) // 2))
            time.sleep(1.5)
            return
        adb("shell", "input", "swipe", "500", "1500", "500", "900", "300")
        time.sleep(1)
    print("Teks di layar:", [n[0] or n[1] for n in nodes() if n[0] or n[1]])
    shot("galat")
    sys.exit(f"Tidak menemukan: {label}")


def wait_for(label, seconds=90):
    """Menunggu teks muncul; menutup dialog "tidak merespons" milik sistem emulator jika ada."""
    end = time.time() + seconds
    while time.time() < end:
        seen = nodes()
        if any(label in (n[0], n[1]) for n in seen):
            return
        blocked = [n[0] for n in seen if "responding" in n[0]]
        if blocked:
            print("Dialog sistem:", blocked)
            if any("MTZet" in b for b in blocked):
                sys.exit("Aplikasi tidak merespons")
            tap("Wait")
        time.sleep(1)
    print("Teks di layar:", [n[0] or n[1] for n in nodes() if n[0] or n[1]])
    sys.exit(f"Tidak muncul: {label}")


def png(w, h, rgb):
    row = b"\0" + bytes(rgb) * w
    chunk = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 2, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(row * h)) + chunk(b"IEND", b"")


def sample(path):
    inner = io.BytesIO()
    with zipfile.ZipFile(inner, "w") as z:
        z.writestr("advance/manifest.xml", "<Lockscreen/>")
    with zipfile.ZipFile(path, "w") as z:
        z.writestr("description.xml", "<theme><title>Contoh Uji</title><designer>Tim Uji</designer><version>1.2</version><uiVersion>14</uiVersion></theme>")
        z.writestr("preview/preview_launcher_0.png", png(270, 585, (32, 110, 140)))
        z.writestr("icons", inner.getvalue())
        z.writestr("lockscreen", inner.getvalue())
        z.writestr("ringtones/ringtone.wav", b"RIFF" + struct.pack("<I", 36 + 16000) + b"WAVEfmt " + struct.pack("<IHHIIHH", 16, 1, 1, 8000, 16000, 2, 16) + b"data" + struct.pack("<I", 16000) + b"\0" * 16000)
        z.writestr("wallpaper/default_wallpaper.jpg", png(540, 1170, (200, 90, 60)))
        z.writestr("com.android.systemui", inner.getvalue())


adb("install", "-r", "MTZet-uji.apk")
adb("logcat", "-c")
# Dialog "tidak merespons" dari aplikasi bawaan emulator menutupi layar; crash MTZet tetap dicek lewat logcat
adb("shell", "settings", "put", "global", "hide_error_dialogs", "1")
adb("shell", "am", "start", "-n", f"{PKG}/com.mtzinstaller.app.MainActivity")
for _ in range(40):  # emulator yang baru menyala bisa lambat membuka aplikasi
    if adb("shell", "pidof", PKG).strip():
        break
    time.sleep(0.5)
time.sleep(1)
shot("0-splash")
wait_for("Nanti saja")
shot("1-popup")
tap("Nanti saja")
shot("2-beranda")
for tab in ("Tema", "Gabung", "Alat", "Penjaga"):
    tap(tab, last=True)
    shot("3-" + tab.lower())
tap("Beranda", last=True)
tap("Bantuan")
shot("4-bantuan")
adb("shell", "input", "keyevent", "BACK")
time.sleep(1)
tap("Terbatas")
shot("5-koneksi")
tap("iAdb")
shot("5-koneksi-iadb")
dump = adb("shell", "dumpsys", "package", PKG)
for need in ("com.iadb.helper.permission.API", "com.iadb.IadbProvider", "rikka.shizuku.ShizukuProvider"):
    assert need in dump, f"Belum terdaftar: {need}"

sample("contoh.mtz")
adb("push", "contoh.mtz", "/sdcard/Download/contoh.mtz")
adb("shell", "content", "call", "--uri", "content://media", "--method", "scan_volume", "--arg", "external_primary")
time.sleep(3)
found = adb("shell", "content", "query", "--uri", "content://media/external/file", "--projection", "_id:_display_name")
m = re.search(r"_id=(\d+), _display_name=contoh\.mtz", found)
if not m:
    sys.exit("File contoh tidak terindeks")
print(adb("shell", "am", "start", "-a", "android.intent.action.VIEW", "-t", "application/octet-stream", "-d", f"content://media/external/file/{m[1]}",
          "--grant-read-uri-permission", "-n", f"{PKG}/com.mtzinstaller.app.MainActivity"))
wait_for("Layar kunci berisi skrip")
shot("6-detail")
texts = [n[0] for n in nodes()]
assert "Contoh Uji" in texts, texts
assert "Layar kunci berisi skrip" in texts, texts


def open_home():
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "am", "start", "-n", f"{PKG}/com.mtzinstaller.app.MainActivity")
    wait_for("Nanti saja")
    tap("Nanti saja")


# Aplikasi Tema versi terkunci: Beranda tetap menawarkan pemasangan langsung, tema lengkap ada di menu lanjutan
print(adb("install", "alat-uji/tema-tiruan-terkunci-debug.apk"))
open_home()
wait_for("Siap pasang langsung")
shot("7-terbatas")
tap("Tema", last=True)
tap("Contoh Uji")
wait_for("Pasang langsung")
tap("Lanjutan: tema lengkap")
tap("Coba tema lengkap")
wait_for("Tetap coba", 20)
shot("7-peringatan")
tap("Tetap coba")
wait_for("Buka kunci")
tap("Buka kunci")
wait_for("Buka kunci pemasangan", 20)
shot("7-panduan-kunci")
tap("Pakai Shizuku atau iAdb")
wait_for("Koneksi", 20)
adb("shell", "input", "keyevent", "BACK")

# Aplikasi Tema versi terbuka: tema harus terkirim langsung, tanpa Shizuku atau iAdb
print(adb("install", "-r", "-g", "alat-uji/tema-tiruan-terbuka-debug.apk"))
open_home()
wait_for("Siap memasang tema")
shot("8-siap")
tap("Tema", last=True)
tap("Contoh Uji")
wait_for("Pasang semua")
tap("Pasang semua")
for _ in range(30):
    got = [n[0] for n in nodes() if n[0].startswith("TIRUAN")]
    if got:
        break
    time.sleep(1)
print("Diterima aplikasi Tema:", got)
assert got and "isi=7" in got[0] and "/Download/MTZet/Contoh_Uji" in got[0], got
adb("shell", "input", "keyevent", "BACK")
wait_for("Ya, tema sudah berubah")
shot("9-konfirmasi")
tap("Ya, tema sudah berubah")
wait_for("Tema terpasang")
shot("9-selesai")
tap("Selesai")
shot("9-beranda")
print([n[0] for n in nodes() if n[0]])
print(adb("shell", "ls", "-l", "/sdcard/Download/MTZet/"))
# HyperOS 4: pintu lama tidak ada. Shizuku asli dinyalakan, lalu tema harus masuk lewat koleksi aplikasi Tema
adb("uninstall", "com.android.thememanager")
print(adb("install", "-g", "alat-uji/tema-tiruan-hilang-debug.apk"))
print(adb("install", "shizuku.apk"))
lib = adb("shell", "pm", "path", "moe.shizuku.privileged.api").split("package:")[1].split("/base.apk")[0].strip()
print("Shizuku:", adb("shell", f"{lib}/lib/x86_64/libshizuku.so")[-300:])
time.sleep(3)
open_home()
tap("Terbatas")
wait_for("Sambungkan")
tap("Sambungkan", last=True)
time.sleep(3)
print("Dialog izin:", [n[0] for n in nodes() if n[0]])
tap("Allow all the time")
wait_for("Lanjut pilih tema")
shot("10-shizuku")
open_home()
wait_for("Shizuku")
tap("Tema", last=True)
tap("Contoh Uji", last=True)
wait_for("Pasang langsung")
tap("Lanjutan: tema lengkap")
tap("Coba tema lengkap")
tap("Tetap coba")
got = []
for _ in range(40):
    got = [n[0] for n in nodes() if n[0].startswith("KOLEKSI")]
    if got:
        break
    time.sleep(1)
print("Dibaca dari koleksi:", got)
if not got:
    print("Teks di layar:", [n[0] for n in nodes() if n[0]])
assert got == ["KOLEKSI Contoh Uji: icons,lockstyle,statusbar,wallpaper"], got
adb("shell", "input", "keyevent", "BACK")
wait_for("Ya, tema sudah berubah")
shot("11-koleksi")

# Pemasangan langsung: tanpa aplikasi Tema dan tanpa Shizuku
adb("uninstall", "com.android.thememanager")
adb("shell", "am", "force-stop", "moe.shizuku.privileged.api")
open_home()
tap("Tema", last=True)
tap("Contoh Uji", last=True)
wait_for("Pasang langsung")
shot("12-langsung")
tap("Pasang langsung")
wait_for("Beri izin nada")  # nada menunggu izin, wallpaper sudah terpasang
tap("Tutup")
adb("shell", "appops", "set", PKG, "WRITE_SETTINGS", "allow")
tap("Pasang langsung")
wait_for("Sudah terpasang")
shot("13-hasil")
seen = [n[0] for n in nodes()]
for need in ("Wallpaper layar utama", "Wallpaper layar kunci", "Nada dering"):
    assert need in seen, seen
tap("Tutup")
tone = adb("shell", "settings", "get", "system", "ringtone").strip()
row = adb("shell", "content", "query", "--uri", "content://media/external/audio/media", "--projection", "_id:_display_name:relative_path")
print("Nada dering:", tone, "|", [l for l in row.splitlines() if "MTZet" in l])
num = re.search(r"/(\d+)(?:\?|$)", tone)
assert num and f"_id={num[1]}, " in row and "Ringtones/MTZet" in row, (tone, row)
adb("shell", "input", "keyevent", "HOME")
time.sleep(4)
open(f"{OUT}/14-layar-utama.png", "wb").write(adb("exec-out", "screencap", "-p", binary=True))
from PIL import Image as _I
im = _I.open(f"{OUT}/14-layar-utama.png").convert("RGB")
near = sum(all(abs(a - b) < 25 for a, b in zip(im.getpixel((x, y)), (200, 90, 60))) for x in range(20, im.width, 60) for y in range(300, im.height - 300, 60))
print("Titik berwarna wallpaper tema di layar utama:", near)
assert near > 100, "Wallpaper layar utama tidak berubah"
adb("shell", "am", "start", "-n", f"{PKG}/com.mtzinstaller.app.MainActivity")
time.sleep(3)

adb("shell", "wm", "size", "2000x1400")
adb("shell", "wm", "density", "240")
time.sleep(4)
shot("9-tablet")
crash = adb("logcat", "-d", "-b", "crash")
anr = [l for l in adb("logcat", "-d", "-s", "ActivityManager:E").splitlines() if "ANR in " + PKG in l]
if PKG in crash or anr:
    print(anr)
    print(crash)
    sys.exit("Ada crash")
print("Semua layar terbuka tanpa crash")

# Pratinjau kecil di log, supaya tampilan bisa dicek tanpa mengunduh artifact
import base64
from PIL import Image
for f in sorted(os.listdir(OUT)):
    im = Image.open(f"{OUT}/{f}").convert("RGB")
    im.thumbnail((900, 860))
    b = io.BytesIO()
    im.save(b, "JPEG", quality=62)
    print(f"PRATINJAU {f} {base64.b64encode(b.getvalue()).decode()}")
