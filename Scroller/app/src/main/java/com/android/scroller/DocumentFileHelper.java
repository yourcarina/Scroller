package com.android.scroller;

import android.content.Context;
import android.net.Uri;
import androidx.documentfile.provider.DocumentFile;
import java.util.List;

public class DocumentFileHelper {
    public static DocumentFile fromTreeUri(Context context, Uri treeUri) {
        return DocumentFile.fromTreeUri(context, treeUri);
    }

    public static void scanDirectoryForVideos(Context context, Uri treeUri, List<Uri> videoUris) {
        DocumentFile treeDir = DocumentFile.fromTreeUri(context, treeUri);
        if (treeDir != null && treeDir.isDirectory()) {
            for (DocumentFile file : treeDir.listFiles()) {
                if (file.isDirectory()) {
                    scanDirectoryForVideos(context, file.getUri(), videoUris);
                } else if (isVideoFile(file)) {
                    videoUris.add(file.getUri());
                }
            }
        }
    }

    private static boolean isVideoFile(DocumentFile file) {
        String mimeType = file.getType();
        return mimeType != null && mimeType.startsWith("video/");
    }
}