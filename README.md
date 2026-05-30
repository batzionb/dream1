# dream1

Java port of [dream](https://github.com/batzionb/dream) — a Paris rooftop platformer — using [jMonkeyEngine](https://jmonkeyengine.org/) 3.6.

## Gameplay

- **Menu:** `1` Ladybug, `2` Rena Rouge, `Enter` to start
- **Move:** arrow keys (camera-relative)
- **Jump:** Space
- **Look:** mouse (while playing)
- **Goal:** reach the golden rooftop platform
- **Combat:** stomp Sapotis from above

## Requirements

- Java 17+
- Maven 3.8+

## Run

```bash
cd dream1
mvn -q exec:java
```

Or build a runnable JAR:

```bash
mvn -q package
java -jar target/dream1-1.0-SNAPSHOT.jar
```

## Assets

Character and background textures are copied from the original `dream` project under `src/main/resources/Assets/textures/`.
