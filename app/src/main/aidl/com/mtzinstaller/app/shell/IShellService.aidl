package com.mtzinstaller.app.shell;

interface IShellService {
    // Kode khusus Shizuku untuk mematikan layanan
    void destroy() = 16777114;
    // Kode khusus iAdb untuk mematikan layanan
    void destroyIadb() = 57320;
    // Baris pertama hasil = kode keluar, sisanya keluaran perintah
    String run(in String[] command) = 1;
}
