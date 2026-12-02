# sisteme-de-operare
IA-241 2026 - Sisteme de operare
Caterina & Vlad

## Run locally

Use JDK 17 and Maven. If you previously built the project with JDK 21, clean the old classes first:

```sh
mvn clean javafx:run
```

After that, `mvn javafx:run` starts the app.

## Run with Docker

### macOS

On macOS, install [XQuartz](https://www.xquartz.org/) (`brew install --cask xquartz`) to display the container's JavaFX window on your desktop. XQuartz normally opens an `xterm` window. To allow the container to connect, run this in macOS Terminal or `xterm`:

```sh
defaults write org.xquartz.X11 nolisten_tcp -bool false
```

Quit XQuartz completely and reopen it with `open -a XQuartz`. If you run the command in XQuartz's `xterm`, switch to macOS Terminal before quitting XQuartz, because quitting also closes `xterm`. After the first installation, you may need to log out and back in.

Run the container with the included launcher, which passes XQuartz authentication to Docker:

```sh
./run-docker.sh
```

The app opens as a desktop window. Press Ctrl+C in the terminal to stop the container. No browser or VNC viewer is needed.

### Windows with WSL 2

Use a WSL 2 distribution with [WSLg](https://learn.microsoft.com/en-us/windows/wsl/tutorials/gui-apps) and [Docker Desktop WSL integration](https://docs.docker.com/desktop/features/wsl/) enabled for that distribution. Docker Desktop must use its WSL 2 engine. If WSLg is missing, run `wsl --update` in Windows PowerShell and restart WSL.

Open the Ubuntu/WSL terminal, change to this project directory, and run:

```sh
sh ./run-docker-wsl.sh
```

The JavaFX window appears on the Windows desktop through WSLg. Press Ctrl+C to stop the container. Run the script inside WSL; opening a `.sh` file from Windows Explorer will only ask which application should open it. XQuartz is only needed on macOS.
