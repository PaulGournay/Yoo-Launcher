# Bouquets du thème Jardin

Scripts qui calculent les fleurs en 3D et les dessinent en ASCII, puis écrivent un fichier par bouquet dans `app/src/main/res/raw`.

- `lily.py` : un lys en nuage de points 3D (6 pétales, tige, bouton), 7 variétés de couleur, 32 étapes d'éclosion
- `species.py` : les six autres fleurs (roses, tournesols, coquelicots, tulipes, marguerites, dahlias) et la composition de leurs bouquets
- `meadow.py` : bleuet, narcisse, muscari, lavande, blé, plumeau et gypsophile
- `scenes.py` : les huit jardins composés et les heures d'ouverture de chaque espèce
- `raster.py` : projection à l'écran et choix d'un caractère par case
- `gen.py` : composition d'un bouquet (tiges, feuilles, herbe), relief et ombres
- `pack.py` : emballe un bouquet dans son fichier `.bin`
- `thumbs.py` : dessine les vignettes des réglages à partir des fichiers `.bin`
- `preview.py` : relit un `.bin` pour en faire des images d'aperçu

## Régénérer

```
pip install numpy scipy pillow
python3 tools/bouquet/gen.py roses
python3 tools/bouquet/thumbs.py
```

Les noms possibles sont `lys`, `roses`, `tournesols`, `coquelicots`, `tulipes`, `marguerites`, `dahlias`, puis `cure`, `avril`, `ete`, `blanc`, `champ`, `pastel`, `muret` et `terrasse`. Compter quelques minutes par bouquet.
L'option `--final` ne calcule que les fleurs ouvertes, pour juger une composition en quelques secondes. La variable `JOBS` règle le nombre de processus et `OUT` le fichier de sortie.
