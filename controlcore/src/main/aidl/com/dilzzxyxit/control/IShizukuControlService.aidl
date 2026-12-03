package com.dilzzxyxit.control;

interface IShizukuControlService {
    void destroy() = 16777114;
    String executeSystemTweak(String command) = 1;
    boolean trimAppCaches(String targetPackage) = 2;
}
