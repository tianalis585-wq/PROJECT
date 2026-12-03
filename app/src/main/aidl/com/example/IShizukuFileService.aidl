package com.example;

interface IShizukuFileService {
    void destroy() = 16777114;
    boolean copyFolderToAndroidData(String sourceDirPath, String targetFolderName) = 1;
    boolean trimAppCaches(String targetPackage) = 2;
    boolean executeSystemTweak(String command) = 3;
    boolean copyFolderToTargetDir(String sourceDirPath, String targetDirPath, String targetFolderName, boolean overwrite) = 4;
}
