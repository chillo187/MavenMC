// true_modmenuapi – the Mod Menu API (TerraformersMC Mod Menu, MIT license) as a small library, bundled in True ModMenu.
// It lets True ModMenu open the settings of every mod that registers them through the Mod Menu API, without the Mod Menu
// mod installed. When Mod Menu is installed, Fabric Loader leaves this library out ("breaks": modmenu) and Mod Menu's
// own API classes are used. ADR-0020. The version follows the Mod Menu release whose API it copies.

plugins {
    id("mavenmc.fabric-mod")
}
