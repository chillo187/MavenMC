# CurseForge – upload template for True mods (owner rule 2026-12-11)

Binding for every chat. When the owner asks to prepare a mod for CurseForge, analyse the mod's **current state**
(code, spec, status file, CHANGELOG, tests) and write `docs/curseforge/TRUE_<NAME>.md` with the structure below.
The owner copies the texts unchanged into CurseForge.

## General rules
- All publication texts are in **English**.
- Professional, natural, compact and easy to understand for Minecraft players. No unnecessary technical terms,
  repetition, marketing phrases or emojis.
- Use the official mod name and the real names of the features.
- Describe every finished, user-relevant function, including optional features and relevant bug fixes. Say when a
  function is off by default or configurable.
- Never present planned, unfinished or non-existent features as available. No unproven claims about compatibility,
  performance or functionality (evidence: tests, release check, measurements per `docs/PERFORMANCE_STANDARDS.md`).
- Group related functions sensibly without leaving out important ones. Order and grouping follow the mod.
- Deliver the texts copy-ready for CurseForge – no analysis or comments inside the publication texts.
- Never name other mods in the feature texts; other mods appear only under Compatibility and Requirements.

## Structure
1. **Mod Name** – the official name, no promotional additions.
2. **Short Description** – one concise sentence with the mod's purpose and main benefit (CurseForge summary field).
3. **Full Description** – an introduction of two to three sentences: what the mod does, its value and what sets it
   apart. Then the sections Features, Compatibility and Requirements.
4. **Features** – every distinct, relevant function gets its own heading and one short explanatory sentence. Use
   understandable feature names and describe the practical benefit for the player or server admin. Closely related
   functions may share one heading.
5. **Compatibility** – short, concrete notes on relevant other mods, existing integrations and known limitations that
   matter to users. Separate confirmed compatibility (tested: CI, release check, owner test) from untested
   compatibility. No blanket compatibility promises.
6. **Requirements** – only mandatory external API, library and dependency mods for this release. Link the official
   CurseForge project pages when they are clearly known (Fabric API:
   https://www.curseforge.com/minecraft/mc-mods/fabric-api) and give version requirements when they really matter.
   Separate client and server requirements if needed. Optional integrations belong under Compatibility.
   True Core is bundled in every True mod jar: list it as the last line
   `- **True Core** – already included in the mod file; no separate download.` so players do not look for it.
   If no additional mods are needed, write: `No additional mods required.`

## Output format (English, Markdown)
The owner pastes the texts into CurseForge with the description editor set to **Markdown**. Every text that is pasted
goes into its own fenced block, so GitHub shows a copy button for it; nothing outside the blocks is pasted.
Inside the description block: no triple backticks; inline `key` names are fine.

````
# True <Name> – CurseForge page

## Mod Name
```text
[Official mod name]
```

## Short Description
```text
[One concise sentence]
```

## Full Description
Paste with the editor set to Markdown:
```markdown
[Introduction in two to three sentences.]

### Features
#### [Feature Name]
[One concise explanatory sentence.]

#### [Feature Name]
[One concise explanatory sentence.]

[Repeat for all relevant features.]

### Compatibility
- **[Relevant mod or integration]** – [concise compatibility information, confirmed or untested].

### Requirements
- **[Required API or library mod](official CurseForge link)** – [version requirement if applicable].
- **True Core** – already included in the mod file; no separate download.
```
````

## Appendix in every `TRUE_<NAME>.md` (not part of the page text)
After the page text, keep three short sections:
- **Get the file from GitHub:** the four steps for the workflow "Release check" (copy them from
  `TRUE_MODMENU.md`, with this mod's name).
- **Upload form:** jar file name (only from the workflow "Release check", artifact `release-jars`, with its SHA-256),
  logo file (400 × 400), class / category, license, release type (Beta), game version, loader, Java version,
  environment (client / server / both), relations (required dependencies).
- **File changelog:** a few lines for the upload form of this version, taken from the mod's CHANGELOG.
