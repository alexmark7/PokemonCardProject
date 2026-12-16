#include <windows.h>
#include <wchar.h>
#include <process.h>

int WINAPI wWinMain(HINSTANCE instance, HINSTANCE previous, PWSTR args, int show) {
    wchar_t path[32768];
    DWORD len = GetModuleFileNameW(NULL, path, 32768);
    if (!len || len >= 32768) return 1;
    *wcsrchr(path, L'\\') = 0;
    if (!SetCurrentDirectoryW(path) ||
        GetFileAttributesW(L"data\\cards.csv") == INVALID_FILE_ATTRIBUTES ||
        GetFileAttributesW(L"collector.jar") == INVALID_FILE_ATTRIBUTES) {
        MessageBoxW(NULL, L"Keep collector.jar and the data folder beside the EXE.", L"Pokémon Collector", MB_ICONERROR);
        return 1;
    }
    const wchar_t *java = L".\\runtime\\bin\\javaw.exe";
    if (GetFileAttributesW(java) == INVALID_FILE_ATTRIBUTES) {
        DWORD home = GetEnvironmentVariableW(L"JAVA_HOME", path, 32768);
        if (home && home < 32768 - 16) {
            wcscat(path, L"\\bin\\javaw.exe");
            java = path;
        } else {
            java = L"javaw.exe";
        }
    }
    intptr_t status = _wspawnlp(_P_WAIT, java, L"javaw.exe",
        L"--add-modules=javafx.controls,javafx.fxml",
        L"--enable-native-access=javafx.graphics",
        L"-cp", L"collector.jar", L"pokemon.Main", NULL);
    if (status != 0)
        MessageBoxW(NULL, L"Could not run Pokémon Collector. Install Liberica JDK 26 Full (with JavaFX) and set JAVA_HOME to its installation directory.", L"Pokémon Collector", MB_ICONERROR);
    return status != 0;
}
