#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include <wchar.h>

// JLI_Launch from the pinned Windows x64 Temurin runtime (libjli/java.h).
typedef int (*Launch)(int, char **, int, const char **, int, const char **,
                      const char *, const char *, const char *, const char *,
                      unsigned char, unsigned char, unsigned char, int);

static int failure(void)
{
    MessageBoxW(NULL, L"Распакуйте архив целиком. Рядом с Tesiliset.exe нужны game.jar и папка runtime.",
                L"Тесилисет", MB_OK | MB_ICONERROR);
    return 1;
}

int WINAPI wWinMain(HINSTANCE instance, HINSTANCE previous, PWSTR args, int show)
{
    static WCHAR directory[32768], alias[32768], library[32768];
    DWORD size = GetModuleFileNameW(NULL, directory, ARRAYSIZE(directory));
    if (!size || size >= ARRAYSIZE(directory)) return failure();
    WCHAR *slash = wcsrchr(directory, L'\\');
    if (!slash) return failure();
    *slash = L'\0';

    // JDK 21 locates its own DLLs through the ANSI file APIs. The executable
    // opts into UTF-8 and uses the short path where the volume supports it.
    size = GetShortPathNameW(directory, alias, ARRAYSIZE(alias));
    LPCWSTR root = size && size < ARRAYSIZE(alias) ? alias : directory;
    if (wcslen(root) + 32 >= ARRAYSIZE(library) || !SetCurrentDirectoryW(root))
        return failure();
    wcscpy(library, root);
    wcscat(library, L"\\runtime\\bin");
    if (!SetDllDirectoryW(library)) return failure();
    wcscat(library, L"\\jli.dll");
    HMODULE module = LoadLibraryW(library);
    if (!module) return failure();
    Launch launch = (Launch)GetProcAddress(module, "JLI_Launch");
    if (!launch) return failure();
    char *options[] = {"javaw", "-Xmx384m", "-jar", "game.jar", NULL};
    return launch(4, options, 0, NULL, 0, NULL, "21.0.13.1", "21", "javaw", "openjdk", 0, 0, 1, 0);
}
