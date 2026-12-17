## Resourcify 1.8.8

Please make sure to report any bugs and/or visual anomalies
on [Resourcify's GitHub](https://github.com/DeDiamondPro/Resourcify/issues) or in
the [Discord](https://dediamondpro.dev/discord).

- Ported to 26.4 Fabric and NeoForge
- Updated MineMark:
    - Fixed a crash in case of invalid HTML tables ([#116](https://github.com/DeDiamondPro/Resourcify/issues/116))
    - Errors while rendering Markdown will now display the error instead of crashing the game
- Fixed a shutdown watchdog report when exiting the game right after downloading a pack
  ([#115](https://github.com/DeDiamondPro/Resourcify/issues/115))
- Massively improved speed of uploading images to the GPU, while also offloading more to a background thread, this will
  reduce stuttering when loading new images, or when loading GIF frames
- Images now receive their size earlier, reducing content shift when loading a page
- Images in expendable section summaries will now show next to the text in a separate column, matching Modrinth
- Resourcify will now reject links other than http (s) from being opened in descriptions. To prevent accidentally
  opening a link like `file://` or `steam://` etc.
- Fixed an issue in the prevention of a zipslip attack. Previously a malformed ZIP entry could be extracted to a sibling
  folder if they started with the same name (for example extracting to `/example` could slip to `/exampleButLonger`).

----------------------------------------------------------------------------------------------------

Looking for a top-notch Minecraft server host? BisectHosting has got you covered! Create your own server
at [bisecthosting.com/diamond](https://bisecthosting.com/diamond?r=resourcify+update) and use code **diamond** to get
25% of your first month while also supporting me!