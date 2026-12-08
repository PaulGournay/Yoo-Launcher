# Bouquet du thème Jardin

Scripts qui calculent les lys en 3D et les dessinent en ASCII, puis écrivent `app/src/main/res/raw/bouquet.bin`.

- `lily.py` : un lys en nuage de points 3D (6 pétales, tige, bouton), 7 variétés de couleur, 32 étapes d'éclosion
- `raster.py` : projection à l'écran et choix d'un caractère par case
- `gen.py` : composition du bouquet (tiges, feuilles, herbe), lance ensuite `pack.py`
- `pack.py` : emballe le tout dans `bouquet.bin`
- `preview.py` : relit un `bouquet.bin` pour en faire des images d'aperçu

## Régénérer

```
pip install numpy scipy pillow
python3 tools/bouquet/gen.py
```

Environ 3 minutes. Le résultat est identique à l'octet près tant que les scripts ne changent pas.
