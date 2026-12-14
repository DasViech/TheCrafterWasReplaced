
package de.dronemod.scripting;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.util.List;

public class ScriptManager {

    private static final String MOD_DIRECTORY = "thecrafterwasreplaced";
    private static final String SCRIPT_DIRECTORY = "scripts";
    private static final String SCRIPT_EXTENSION = ".drone";

    private final Path scriptDirectory;

    public ScriptManager() {
        Path configDirectory = FabricLoader.getInstance().getConfigDir();

        this.scriptDirectory = configDirectory
                .resolve(MOD_DIRECTORY)
                .resolve(SCRIPT_DIRECTORY);

        try {
            Files.createDirectories(scriptDirectory);
        } catch (IOException e) {
            throw new RuntimeException("Could not create script directory", e);
        }
    }

    public Path getScriptDirectory() {
        return scriptDirectory;
    }

    public List<String> getAvailableScripts() {
        try (var files = Files.list(scriptDirectory)) {
            return files
                    .filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(SCRIPT_EXTENSION))
                    .map(name -> name.substring(
                            0, name.length() - SCRIPT_EXTENSION.length()
                    ))
                    .toList();
        } catch (IOException e) {
            throw new RuntimeException("Could not list scripts", e);
        }
    }

    public String loadScript(String scriptName) {
        if (!isValidScriptName(scriptName)) {
            throw new IllegalArgumentException("Invalid script name: " + scriptName);
        }

        Path scriptPath = scriptDirectory
                .resolve(scriptName + SCRIPT_EXTENSION)
                .normalize();

        if (!scriptPath.startsWith(scriptDirectory)) {
            throw new IllegalArgumentException("Invalid script path");
        }

        if (!Files.isRegularFile(scriptPath)) {
            throw new RuntimeException("Script file not found: " + scriptName);
        }

        try {
            return Files.readString(scriptPath, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Could not load script: " + scriptName, e);
        }
    }

    private boolean isValidScriptName(String scriptName) {
        return scriptName != null
                && scriptName.matches("[a-zA-Z0-9_-]+");
    }

}
