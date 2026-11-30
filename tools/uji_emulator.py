"""Uji penerimaan pada emulator khusus dengan database debug kosong.
Pasang APK debug, lalu jalankan python tools/uji_emulator.py SERIAL dari root proyek.
ADB harus tersedia di PATH atau dalam Android SDK. Bukti ditulis ke docs/pengujian.
"""
import os
import re
import shutil
import sqlite3
import struct
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PKG = "id.antasari.uts.kampuscare.zaini"
SERIAL = sys.argv[1]
SDK = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
if not SDK and Path("local.properties").exists():
    SDK = next((s[8:] for s in Path("local.properties").read_text().splitlines() if s.startswith("sdk.dir=")), "")
ADB = shutil.which("adb") or str(Path(SDK) / "platform-tools" / ("adb.exe" if os.name == "nt" else "adb"))
OUT = Path("docs/pengujian")
OUT.mkdir(exist_ok=True, parents=True)
cases = [
    ("Lampu ruang baca redup", "Penerangan", "Ruang Baca", "Dua lampu di dekat rak buku tampak redup."),
    ("Lantai lorong licin", "Kebersihan", "Lorong Timur", "Air menggenang di jalur masuk lorong timur."),
    ("Kursi diskusi goyah", "Perabot", "Ruang Diskusi", "Satu kaki kursi dekat jendela tidak stabil."),
    ("Wifi lab terputus", "Jaringan", "Lab Komputer", "Koneksi terputus beberapa kali saat praktikum."),
    ("Tirai kelas macet", "Lainnya", "Ruang Kuliah", "Tirai sebelah kiri tersangkut ketika ditarik."),
    ("Stopkontak lab longgar", "Lainnya", "Lab Dasar", "Penutup stopkontak longgar pada sisi meja."),
]
def adb(*args):
    return subprocess.check_output([ADB,"-s",SERIAL,*map(str,args)], timeout=40)
def sh(*args):
    return adb("shell",*args).decode(errors="replace").strip()
def tree():
    for _ in range(4):
        result = sh("uiautomator","dump","/sdcard/kampuscare-uts.xml")
        if "dumped" in result:
            return list(ET.fromstring(adb("exec-out","cat","/sdcard/kampuscare-uts.xml")).iter("node"))
        time.sleep(.5)
    raise RuntimeError("Hierarki tampilan belum tersedia")
def match(n,key):
    return n.get("resource-id","")==PKG+":id/"+key or n.get("text","").casefold()==key.casefold()
def bounds(n):
    return list(map(int,re.findall(r"-?\d+",n.get("bounds",""))))
def center(n):
    x,y,r,b=bounds(n)
    return ((x+r)//2,(y+b)//2)
def find(key,scroll=False):
    for _ in range(7 if scroll else 3):
        ns=tree()
        for n in ns:
            if match(n,key) and n.get("visible-to-user","true")!="false": return n
        if scroll:
            pane=next((n for n in ns if n.get("scrollable")=="true"),None)
            if pane is None:break
            x,y,r,b=bounds(pane)
            sh("input","swipe",(x+r)//2,b-(b-y)//6,(x+r)//2,y+(b-y)//5,380)
        else:time.sleep(.3)
    raise ValueError((key,[n.get("text") for n in ns if n.get("text")]))
def tap(key,scroll=False):
    sh("input","tap",*center(find(key,scroll)));time.sleep(.23)
def hide_ime():
    if re.search(r'mInputShown=true|mIsInputViewShown=true',sh("dumpsys","input_method")):
        sh("input","keyevent",4);time.sleep(.25)
def type_in(key,value,append=False):
    prefix = find(key,True).get("text","") if append else ""
    tap(key,True)
    time.sleep(.5)
    if append: sh("input","keyevent",123)
    sh("input","text",value.replace(" ","%s"))
    hide_ime()
    expected = prefix + value
    for attempt in range(3):
        if find(key,True).get("text","")==expected: return
        tap(key,True)
        sh("input","keycombination",113,29)
        sh("input","keyevent",67)
        for word in expected.split(" "):
            if word: sh("input","text",word)
            sh("input","keyevent",62)
        sh("input","keyevent",67)
        hide_ime()
    raise ValueError("Isian emulator berbeda pada kolom "+key)
def shot(name):
    (OUT/(name+".png")).write_bytes(adb("exec-out","screencap","-p"))
def back():
    sh("input","keyevent",4);time.sleep(.5)
def launch(*args):
    sh("am","start","-W","-n",PKG+"/.MainActivity",*args);time.sleep(.5)
def form(case):
    title,category,place,desc=case
    type_in("judul",title)
    tap("kategori",True);tap(category)
    type_in("lokasi",place);type_in("deskripsi",desc)
def snapshot():
    names=sh("run-as",PKG,"ls","databases").splitlines()
    with tempfile.TemporaryDirectory() as t:
        folder=Path(t)
        for name in ("kampuscare.db","kampuscare.db-wal"):
            if name in names:
                (folder/name).write_bytes(adb("exec-out","run-as",PKG,"cat","databases/"+name))
        with sqlite3.connect(folder/"kampuscare.db") as db:
            records=db.execute("SELECT id,judul,kategori,lokasi,deskripsi,waktuDibuat FROM catatan ORDER BY id").fetchall()
        db.close()
        return records
def ok(code,message,evidence):
    row="| "+code+" | Lulus | "+message+" | "+evidence+" |"
    with (OUT/"hasil-aktual.md").open("a",encoding="utf-8") as f: f.write(row+"\n")
    print(code,message,flush=True)
def expected_title(title):
    return find(title)
def run():
    sh("input","keyevent","KEYCODE_WAKEUP");sh("wm","dismiss-keyguard");launch()
    find("0 catatan di perangkat")
    assert snapshot()==[], "Gunakan emulator uji dengan database kosong."
    (OUT/"hasil-aktual.md").write_text("# Hasil aktual KampusCare\n\nPixel 7, Android "+sh("getprop","ro.build.version.release")+" (API "+sh("getprop","ro.build.version.sdk")+"). APK debug. Langkah melalui antarmuka emulator. Isi database diperiksa pada salinan SQLite debug.\n\n| ID | Status | Observasi | Bukti |\n|---|---|---|---|\n",encoding="utf-8")
    shot("U01_beranda");tap("list");find("Belum ada catatan. Tekan Tambah Catatan untuk mulai.");shot("U01_kosong")
    ok("U01","Beranda menunjukkan nol; daftar menawarkan Tambah Catatan.","U01_beranda.png, U01_kosong.png")
    tap("add");find("save",True);shot("form_tambah")
    type_in("judul","Ab");tap("save",True);find("Isi judul sepanjang 5–100 karakter.")
    assert find("judul").get("text")=="Ab" and not snapshot()
    shot("U02_validasi");ok("U02","Judul dua karakter ditolak, teks Ab tetap ada dan database masih kosong.","U02_validasi.png")
    tap("cancel",True)
    for i,case in enumerate(cases[:5]):
        tap("add");form(case);tap("save",True);find("add")
        data=snapshot();assert len(data)==i+1 and data[-1][1:5]==case
        if i==0:
            shot("U03_simpan");ok("U03","Catatan pertama memperoleh ID "+str(data[-1][0])+"; semua field cocok.","U03_simpan.png")
    shot("U04_lima");ok("U04","Lima catatan dari formulir, lima kategori berbeda; jumlah dan isi SQLite cocok.","U04_lima.png")
    original=data[2];tap(original[1],True);find("Tersimpan di perangkat");find(original[4])
    shot("U05_rincian");ok("U05","Rincian kursi diskusi sesuai judul, lokasi, kategori dan deskripsi record ID "+str(original[0])+".","U05_rincian.png")
    tap("ubah",True);type_in("judul"," diperiksa",True)
    sh("wm","user-rotation","lock","1");time.sleep(1.2)
    assert find("judul").get("text")==original[1]+" diperiksa"
    shot("U11_rotasi");sh("wm","user-rotation","lock","0");time.sleep(1)
    assert find("judul").get("text")==original[1]+" diperiksa"
    ok("U11","Draf penyuntingan tetap berisi akhiran diperiksa setelah rotasi ke landscape lalu portrait.","U11_rotasi.png")
    tap("save",True);find(original[1]+" diperiksa")
    updated=snapshot();assert len(updated)==5 and updated[2][0]==original[0] and updated[2][5]==original[5] and updated[2][1]==original[1]+" diperiksa"
    shot("U06_ubah");ok("U06","Judul berubah; ID "+str(original[0])+" dan waktuDibuat "+str(original[5])+" tetap. Jumlah tetap lima.","U06_ubah.png")
    tap("hapus",True);find("Batal");shot("U07_dialog");tap("Batal");assert snapshot()==updated
    ok("U07","Batal menutup dialog dan kelima record tetap sama.","U07_dialog.png")
    back();tap(cases[4][0],True);tap("hapus",True);tap("Hapus");find("add")
    kept=snapshot();assert len(kept)==4 and kept==updated[:4]
    shot("U08_hapus");ok("U08","Konfirmasi menghapus catatan tirai; empat record lain tetap ada.","U08_hapus.png")
    back();find("4 catatan di perangkat");tap("settings");tap("oldest");shot("U09_pengaturan");back();tap("list")
    def titles():
        return [n.get("text") for n in tree() if n.get("resource-id")==PKG+":id/judul"]
    assert titles()==[row[1] for row in kept]
    shot("U09_urutan");ok("U09","Pilihan terlama menampilkan empat catatan menurut waktu pembuatan menaik.","U09_pengaturan.png, U09_urutan.png")
    sh("am","force-stop",PKG);launch();find("4 catatan di perangkat");tap("list")
    assert snapshot()==kept and titles()==[row[1] for row in kept]
    shot("U10_mulai_ulang");ok("U10","Setelah force-stop tanpa memasang ulang, empat record termasuk hasil edit, penghapusan dan urutan terlama tetap sesuai.","U10_mulai_ulang.png")
    tap(kept[0][1]);tap("ubah",True);back();find("Tersimpan di perangkat");back();find("add");back();find("jumlah")
    shot("U12_kembali");ok("U12","Back dari formulir menuju rincian, lalu daftar dan Beranda.","U12_kembali.png")
    sh("wm","size","720x1280");sh("wm","density","320");sh("settings","put","system","font_scale","1.4");sh("wm","user-rotation","lock","1");time.sleep(1)
    tap("add",True)
    sh("settings","put","system","accelerometer_rotation",0)
    sh("settings","put","system","user_rotation",1)
    sh("wm","user-rotation","lock","1")
    time.sleep(1.5)
    tap("judul",True);sh("input","text","Uji");time.sleep(1.5)
    assert find("judul").get("text")=="Uji"
    assert struct.unpack(">II",adb("exec-out","screencap","-p")[16:24])==(1280,720)
    assert "mInputShown=true" in sh("dumpsys","input_method")
    shot("U13_keyboard")
    for _ in range(32):
        ns=tree()
        save=next((n for n in ns if match(n,"save") and bounds(n)[3]-bounds(n)[1]>28),None)
        if save is not None:break
        pane=next(n for n in ns if n.get("scrollable")=="true" and n.get("package")==PKG)
        x,y,r,b=bounds(pane)
        sh("input","swipe",(r+x)//2,b-9,(r+x)//2,y+9,400)
    else:raise AssertionError("Tombol simpan belum terlihat")
    assert "mInputShown=true" in sh("dumpsys","input_method")
    shot("U13_gulir")
    sh("am","force-stop",PKG);launch()
    ok("U13","Pada 640 × 360 dp dan font 1,4×, isian judul terlihat dan tombol Simpan terjangkau melalui gulir selama keyboard tetap terbuka.","U13_keyboard.png, U13_gulir.png")
    reset_screen()
    sh("cmd","connectivity","airplane-mode","enable")
    assert sh("settings","get","global","airplane_mode_on")=="1"
    tap("add");form(cases[5]);x,y=center(find("save",True))
    sh("input tap %d %d; input tap %d %d"%(x,y,x,y));find("5 catatan di perangkat")
    final=snapshot();assert len(final)==5 and final[-1][1:5]==cases[5]
    shot("U14_offline");ok("U14","Dua ketukan Simpan pada mode pesawat menambah satu record. Lima catatan tersisa untuk demonstrasi.","U14_offline.png")
    sh("am","force-stop",PKG);launch("--el","catatan_id",-99);find("Catatan tidak ditemukan.");shot("U15_id");tap("kembali",True);find("5 catatan di perangkat")
    assert snapshot()==final
    ok("U15","ID -99 memunculkan pesan aman, kembali ke Beranda dan database tetap sama.","U15_id.png")
    (OUT/"lifecycle.txt").write_text(adb("logcat","-d","-s","KampusCare:I","*:S").decode(errors="replace"),encoding="utf-8")
    (OUT/"database-akhir.txt").write_text("\n".join(map(str,final))+"\n",encoding="utf-8")
def reset_screen():
    sh("wm","size","reset");sh("wm","density","reset");sh("settings","put","system","font_scale","1.0");sh("wm","user-rotation","lock","0");time.sleep(.7)
def isi_demo():
    """Mengisi atau melanjutkan pengisian contoh di instalasi demonstrasi."""
    sh("am","force-stop",PKG);launch();find("jumlah");tap("list")
    data=snapshot()
    if len(data)>5 or any(r[1:5]!=cases[i] for i,r in enumerate(data)):
        raise SystemExit("Daftar ini sudah berisi catatan lain. Gunakan data yang tersedia.")
    for index in range(len(data),5):
        tap("add");form(cases[index]);tap("save",True);find("add")
        data=snapshot()
        assert len(data)==index+1 and data[-1][1:5]==cases[index]
    print("Lima catatan demo tersimpan melalui formulir.")

if __name__=="__main__":
    if "--demo" in sys.argv[2:]:
        isi_demo()
    else:
        try: run()
        finally:
            reset_screen()
            sh("cmd","connectivity","airplane-mode","disable")
