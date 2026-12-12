package app.gamedab.io;

interface IKeyService {
    void destroy() = 16777114;
    void injectKey(int keyCode, int action) = 1;
}
