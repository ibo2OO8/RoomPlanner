# 3D model assets

The detailed viewer loads the bundled GLB files from `app/src/main/assets/models/realistic/`.
They include their PBR textures and are normalized by `FurnitureModelCatalog` to each
furniture item's dimensions.

The GLBs come from Mint's free model library. Each file name is the model slug, so its source
page is `https://mint.gg/free-3d-models/<file-name-without-.glb>`. Mint publishes these library
models under CC0 1.0 Universal, including the embedded textures. See the [Mint home and furniture
collection](https://mint.gg/free-3d-models/collection/home-and-furniture) and the
[CC0 1.0 deed](https://creativecommons.org/publicdomain/zero/1.0/).

There are 103 detailed GLBs mapped across all 107 `FurnitureType` values. Types without a
matching standalone source model share the closest recognizable model in the same room or
furniture category.

## Optimization

The bundled GLBs are optimized with `tools/optimize-models` (textures 2048x2048 -> 512x512 JPEG,
mesh simplified to about 4k triangles). Total size 148.8 MB -> 28.1 MB; GPU texture memory per
model is about 4 MB instead of about 67 MB. Bounding boxes change by at most 1.2 cm, so the
`boundsByModel` values in `FurnitureModelCatalog` stay valid. The original heavy files remain in
git history (commit 4f49beb).
