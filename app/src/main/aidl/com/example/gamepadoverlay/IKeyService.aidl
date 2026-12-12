package com.example.gamepadoverlay;

interface IKeyService {
    void destroy() = 16777114;
    void injectKey(int keyCode, int action) = 1;
}
