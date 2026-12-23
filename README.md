# Killstreak (Minecraft 1.21.11 — Fabric)

Клиентский мод для Minecraft **1.21.11 (Fabric)** с автоматической сборкой через **GitHub Actions**.

## Как собрать `.jar` через GitHub (без установки Java и Gradle)
1. Создайте новый репозиторий на GitHub (например `killstreak-mod`).
2. Распакуйте этот архив и загрузите все файлы **включая папку `.github`** в корень репозитория (через `git push` или кнопку **Add file → Upload files**; при загрузке через браузер убедитесь, что файл `.github/workflows/build.yml` создался).
3. Перейдите во вкладку **Actions** в репозитории.
4. Дождитесь завершения запуска **Build Killstreak Mod** (или запустите его вручную кнопкой **Run workflow**).
5. Откройте завершённый запуск и скачайте артефакт **`killstreak-1.21.11-jar`** — внутри будет готовый `killstreak-1.0.0.jar`.
6. Положите его в `.minecraft/mods/` вместе с **Fabric API** и **Mod Menu** для `1.21.11`.

## Свой звук и настройки
- Настройки открываются через **Mod Menu** напротив мода **Killstreak**.
- Для своего звука положите `.wav`-файл в `.minecraft/config/killstreak/sounds/` (кнопка **Папка звуков**) и укажите его имя (например `kill.wav`), либо впишите ID звука Minecraft (например `minecraft:entity.experience_orb.pickup`).
