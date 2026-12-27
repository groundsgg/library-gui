# Changelog

## [1.1.0](https://github.com/groundsgg/library-gui/compare/v1.0.1...v1.1.0) (2026-12-27)


### Features

* **gui:** add game hub dialogs and hover targets ([#59](https://github.com/groundsgg/library-gui/issues/59)) ([09b2b43](https://github.com/groundsgg/library-gui/commit/09b2b43432597148f193b35ec32afbfbc3505978))
* **gui:** add hover feedback to dialog controls and tabs ([#55](https://github.com/groundsgg/library-gui/issues/55)) ([7787659](https://github.com/groundsgg/library-gui/commit/7787659aaf2ba696aea8a8d531907b85d0b34177))
* **gui:** add paged card dialogs with stable controls ([#50](https://github.com/groundsgg/library-gui/issues/50)) ([5cd0a9e](https://github.com/groundsgg/library-gui/commit/5cd0a9e2692fd96248d68e0bc08d706106857713))
* **gui:** place the queue pulse in the active game card ([#56](https://github.com/groundsgg/library-gui/issues/56)) ([fa370da](https://github.com/groundsgg/library-gui/commit/fa370dab3f0ced7fb40de76a8a64fb0db692c572))
* **gui:** render illustrated game selection and queue controls ([#52](https://github.com/groundsgg/library-gui/issues/52)) ([5a634b9](https://github.com/groundsgg/library-gui/commit/5a634b9ae24623abcf4df63db19bd2768c365559))
* **gui:** support format 104 text shaders for Minecraft 26.4.1 ([#53](https://github.com/groundsgg/library-gui/issues/53)) ([4e3b2b2](https://github.com/groundsgg/library-gui/commit/4e3b2b28f462d726393f59c60df83a12b2ea6c20))


### Bug Fixes

* **gui:** center queue dots and game button labels ([#58](https://github.com/groundsgg/library-gui/issues/58)) ([800ce1d](https://github.com/groundsgg/library-gui/commit/800ce1da75d3889aebddd69680c5ad0cfcc71ccb))
* **gui:** identify the hovered strip on scrollable game cards ([#54](https://github.com/groundsgg/library-gui/issues/54)) ([4e74ab2](https://github.com/groundsgg/library-gui/commit/4e74ab2973b84ac2a3b42238d8f172f7de1ffcac))
* **gui:** keep availability checks inside the queue card ([#57](https://github.com/groundsgg/library-gui/issues/57)) ([9c9ac89](https://github.com/groundsgg/library-gui/commit/9c9ac89948b1ef16723152bcecb1c77a98687163))

## [1.0.1](https://github.com/groundsgg/library-gui/compare/v1.0.0...v1.0.1) (2026-10-14)


### Bug Fixes

* **deps:** expose library-i18n 0.3.0 ([#48](https://github.com/groundsgg/library-gui/issues/48)) ([d541759](https://github.com/groundsgg/library-gui/commit/d541759bc8e61cfb8c306f1f1eb4d788a7ead1a7))

## [1.0.0](https://github.com/groundsgg/library-gui/compare/v0.13.1...v1.0.0) (2026-10-06)


### ⚠ BREAKING CHANGES

* themes with frames must declare PackFormat(97); the shader no longer works on 26.2 clients.

### Features

* port the text shader to minecraft 26.3 ([#46](https://github.com/groundsgg/library-gui/issues/46)) ([7ed6679](https://github.com/groundsgg/library-gui/commit/7ed6679260e2837fb8697fae79dbc6cca939b9da))

## [0.13.1](https://github.com/groundsgg/library-gui/compare/v0.13.0...v0.13.1) (2026-08-23)


### Bug Fixes

* **menu:** a Bedrock tap runs the button the player pressed ([#44](https://github.com/groundsgg/library-gui/issues/44)) ([604128f](https://github.com/groundsgg/library-gui/commit/604128f25d8e220dd0348d16359b9a2e1478b150))

## [0.13.0](https://github.com/groundsgg/library-gui/compare/v0.12.0...v0.13.0) (2026-08-22)


### Features

* **menu:** what sits beside the list, not in it ([#42](https://github.com/groundsgg/library-gui/issues/42)) ([91c7fc7](https://github.com/groundsgg/library-gui/commit/91c7fc772ffaaa714dab1e7486953fff6a7d663f))

## [0.12.0](https://github.com/groundsgg/library-gui/compare/v0.11.0...v0.12.0) (2026-08-22)


### Features

* **menu:** an entry can carry a stack size ([#40](https://github.com/groundsgg/library-gui/issues/40)) ([9dc10b5](https://github.com/groundsgg/library-gui/commit/9dc10b5076872be6ea2fa0456a4e253c73daf73d))

## [0.11.0](https://github.com/groundsgg/library-gui/compare/v0.10.0...v0.11.0) (2026-08-22)


### Features

* **menu:** a tab can say something under its name ([#38](https://github.com/groundsgg/library-gui/issues/38)) ([829465c](https://github.com/groundsgg/library-gui/commit/829465cc16dabf2d8256586f46b2014194efd4eb))

## [0.10.0](https://github.com/groundsgg/library-gui/compare/v0.9.0...v0.10.0) (2026-08-22)


### Features

* **menu:** tabs, because two menus were already building them by hand ([#36](https://github.com/groundsgg/library-gui/issues/36)) ([868a2ff](https://github.com/groundsgg/library-gui/commit/868a2ff27023ba95ffbdcb7fb57c48346aa0c598))

## [0.9.0](https://github.com/groundsgg/library-gui/compare/v0.8.0...v0.9.0) (2026-08-22)


### Features

* **menu:** carry several description lines and a later list ([#34](https://github.com/groundsgg/library-gui/issues/34)) ([06161ce](https://github.com/groundsgg/library-gui/commit/06161cec1359ecd669443ab9690d0e7da846fae0))

## [0.8.0](https://github.com/groundsgg/library-gui/compare/v0.7.1...v0.8.0) (2026-08-22)


### Features

* **menu:** describe a menu by what it offers, not where it draws ([#32](https://github.com/groundsgg/library-gui/issues/32)) ([79da2f4](https://github.com/groundsgg/library-gui/commit/79da2f4d470bde665b604470a38b4ba9670d3870))

## [0.7.1](https://github.com/groundsgg/library-gui/compare/v0.7.0...v0.7.1) (2026-08-22)


### Bug Fixes

* **bedrock:** send the form and register the listener together ([#30](https://github.com/groundsgg/library-gui/issues/30)) ([ad927eb](https://github.com/groundsgg/library-gui/commit/ad927eba7f9f290e49a9db06d7dbe29fab6981eb))

## [0.7.0](https://github.com/groundsgg/library-gui/compare/v0.6.0...v0.7.0) (2026-08-21)


### Features

* **bedrock:** render confirm and text input as native forms ([#28](https://github.com/groundsgg/library-gui/issues/28)) ([3262acf](https://github.com/groundsgg/library-gui/commit/3262acf617364a17ae4fce8a147ac8bb0b92d3f4))

## [0.6.0](https://github.com/groundsgg/library-gui/compare/v0.5.0...v0.6.0) (2026-08-11)


### Features

* **examples:** an image the server draws, in a GUI ([#21](https://github.com/groundsgg/library-gui/issues/21)) ([d96b5ee](https://github.com/groundsgg/library-gui/commit/d96b5ee2a2ca3c1e609618b67325d3d305aa28b6))
* **pack:** add typed theme contributions ([#27](https://github.com/groundsgg/library-gui/issues/27)) ([385ea9b](https://github.com/groundsgg/library-gui/commit/385ea9b5a0aa5ec484941b77e0327c371b3a036a))


### Bug Fixes

* **theme:** centre the nudge that recovers the screen size ([#25](https://github.com/groundsgg/library-gui/issues/25)) ([f2961c3](https://github.com/groundsgg/library-gui/commit/f2961c3180fab07dbc2f78d80498acb244041300))

## [0.5.0](https://github.com/groundsgg/library-gui/compare/v0.4.0...v0.5.0) (2026-08-10)


### Features

* **pack:** let a theme say what it takes from the client ([#22](https://github.com/groundsgg/library-gui/issues/22)) ([78e89e0](https://github.com/groundsgg/library-gui/commit/78e89e0429cd6aff47826d92373e761c92d23824))


### Performance Improvements

* **theme:** one glyph per sprite, not per name ([#19](https://github.com/groundsgg/library-gui/issues/19)) ([536c3bc](https://github.com/groundsgg/library-gui/commit/536c3bcdab3fbd40585946be8926426078e535ca))

## [0.4.0](https://github.com/groundsgg/library-gui/compare/v0.3.0...v0.4.0) (2026-08-10)


### Features

* **art:** derive a control's hit area from its own artwork ([#17](https://github.com/groundsgg/library-gui/issues/17)) ([b63a14c](https://github.com/groundsgg/library-gui/commit/b63a14c8ec27e20422476277df1f783e96b35188))
* **layout:** name the rectangles both halves were describing separately ([#12](https://github.com/groundsgg/library-gui/issues/12)) ([2678ac1](https://github.com/groundsgg/library-gui/commit/2678ac1439dd2a9c8d7f9df433141f2c987ecdb5))
* **theme:** animate a marker by re-sending the slot it rides in ([#14](https://github.com/groundsgg/library-gui/issues/14)) ([c730e6a](https://github.com/groundsgg/library-gui/commit/c730e6a0b24622427ef50a10e6ef9ab38e6e1752))
* **theme:** draw a control at any width from three sprites ([#16](https://github.com/groundsgg/library-gui/issues/16)) ([5636c9e](https://github.com/groundsgg/library-gui/commit/5636c9ec883df95d6684bf014b12dddf43150b4a))
* **theme:** one sprite for every value of a bar ([#15](https://github.com/groundsgg/library-gui/issues/15)) ([669fa26](https://github.com/groundsgg/library-gui/commit/669fa2646b5884125ca0cadb2ae05a71b9d5f926))

## [0.3.0](https://github.com/groundsgg/library-gui/compare/v0.2.0...v0.3.0) (2026-08-10)


### Features

* resource-pack GUI theming with markers, runtime text and tinting ([bffc7c0](https://github.com/groundsgg/library-gui/commit/bffc7c00756ef18a38e5379657e877608792460b))

## [0.2.0](https://github.com/groundsgg/library-gui/compare/v0.1.0...v0.2.0) (2026-08-09)


### Features

* **minestom:** support 26.2 ([#9](https://github.com/groundsgg/library-gui/issues/9)) ([27f0321](https://github.com/groundsgg/library-gui/commit/27f03219dbcf4280a9be8ef22cbd7acbf0307452))

## 0.1.0 (2026-07-31)


### Features

* layout dsl, i18n bridge, heads, nav, confirm, async, cooldown, toggles, animation ([#2](https://github.com/groundsgg/library-gui/issues/2)) ([7b4ec5b](https://github.com/groundsgg/library-gui/commit/7b4ec5b9c2234c96595e14f5fd4e3a72bb0cf511))
* minestom inventory gui dsl with signals, pagination and anvil input ([#1](https://github.com/groundsgg/library-gui/issues/1)) ([f456053](https://github.com/groundsgg/library-gui/commit/f45605390d78a74d5eb62d641a38d14edc57c40f))
