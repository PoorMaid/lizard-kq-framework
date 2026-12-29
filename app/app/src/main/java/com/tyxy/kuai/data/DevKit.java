package com.tyxy.kuai.data;

import android.content.Context;
import android.net.Uri;
import android.provider.DocumentsContract;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class DevKit {

    public static final String ROOT = "蜥蜴快程序开发套件";

    public static String export(Context c, Uri tree, String name) throws Exception {
        String treeDoc = DocumentsContract.getTreeDocumentId(tree);
        Uri dir = DocumentsContract.buildDocumentUriUsingTree(tree, treeDoc);
        Uri doc = DocumentsContract.createDocument(c.getContentResolver(), dir, "application/zip", name);
        if (doc == null) {
            throw new Exception("无法在所选目录创建文件");
        }
        OutputStream os = c.getContentResolver().openOutputStream(doc, "w");
        if (os == null) {
            throw new Exception("无法写入所选目录");
        }
        ZipOutputStream zo = new ZipOutputStream(os);
        zo.setLevel(6);
        int n = pack(c, "devkit", ROOT, zo);
        zo.finish();
        zo.close();
        os.close();
        return "已导出 " + n + " 个文件到所选目录：" + name;
    }

    private static int pack(Context c, String assetDir, String zipDir, ZipOutputStream zo) throws Exception {
        String[] list = c.getAssets().list(assetDir);
        if (list == null || list.length == 0) {
            return 0;
        }
        int n = 0;
        byte[] buf = new byte[32768];
        for (String name : list) {
            String assetPath = assetDir + "/" + name;
            String zipPath = zipDir + "/" + name;
            String[] sub = c.getAssets().list(assetPath);
            if (sub != null && sub.length > 0) {
                ZipEntry de = new ZipEntry(zipPath + "/");
                de.setTime(0);
                zo.putNextEntry(de);
                zo.closeEntry();
                n += pack(c, assetPath, zipPath, zo);
                continue;
            }
            InputStream in = c.getAssets().open(assetPath);
            ZipEntry e = new ZipEntry(zipPath);
            e.setTime(0);
            zo.putNextEntry(e);
            int r;
            while ((r = in.read(buf)) > 0) {
                zo.write(buf, 0, r);
            }
            zo.closeEntry();
            in.close();
            n++;
        }
        return n;
    }
}
