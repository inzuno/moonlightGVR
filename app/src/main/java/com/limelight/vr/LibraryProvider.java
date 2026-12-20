package com.limelight.vr;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

import com.limelight.BuildConfig;
import com.limelight.computers.ComputerDatabaseManager;
import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.nvstream.http.NvApp;
import com.limelight.nvstream.http.NvHTTP;
import com.limelight.utils.CacheHelper;

import java.io.StringReader;
import java.util.List;

/**
 * Bibliothèque de jeux exposée au lanceur OpenGVR (lecture seule, protégée par une
 * permission de signature) :
 *  - content://library.&lt;appli&gt;/computers          : uuid, name
 *  - content://library.&lt;appli&gt;/apps/&lt;uuid&gt;        : app_id, app_name, hdr
 * Les jaquettes sont servies par PosterContentProvider (poster.&lt;appli&gt;/boxart/&lt;uuid&gt;/&lt;app_id&gt;).
 * Pour lancer un jeu : ShortcutTrampoline avec les extras UUID, AppId, AppName, HDR.
 */
public class LibraryProvider extends ContentProvider {
    public static final String AUTHORITY = "library." + BuildConfig.APPLICATION_ID;

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        List<String> seg = uri.getPathSegments();
        if (seg.isEmpty()) {
            return null;
        }
        if ("computers".equals(seg.get(0))) {
            MatrixCursor c = new MatrixCursor(new String[]{"uuid", "name"});
            ComputerDatabaseManager db = new ComputerDatabaseManager(getContext());
            try {
                for (ComputerDetails d : db.getAllComputers()) {
                    c.addRow(new Object[]{d.uuid, d.name});
                }
            } finally {
                db.close();
            }
            return c;
        }
        if ("apps".equals(seg.get(0)) && seg.size() >= 2) {
            MatrixCursor c = new MatrixCursor(new String[]{"app_id", "app_name", "hdr"});
            try {
                String raw = CacheHelper.readInputStreamToString(
                        CacheHelper.openCacheFileForInput(getContext().getCacheDir(), "applist", seg.get(1)));
                for (NvApp app : NvHTTP.getAppListByReader(new StringReader(raw))) {
                    c.addRow(new Object[]{app.getAppId(), app.getAppName(), app.isHdrSupported() ? 1 : 0});
                }
            } catch (Exception e) {
                // Pas encore de liste en cache pour ce PC : curseur vide
            }
            return c;
        }
        return null;
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("lecture seule");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("lecture seule");
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("lecture seule");
    }
}
