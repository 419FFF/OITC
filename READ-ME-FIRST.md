# Building this fork

This source was recovered by decompiling a build of the fork, so comments and some local variable names
from the original code are gone. There is no Maven build; it compiles with `javac` through one script.

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1
```

The jar lands in `build\one-in-the-chamber-2.7.9.jar`. The script expects JDK 17 at the path set near the
top of `build.ps1`.

- `src\main\java` - the plugin's code
- `src\main\resources` - plugin.yml and the default configs
- `lib\bundled-libraries.jar` - libraries that ship inside the jar, kept as-is
- `lib\compile` - jars needed to compile
