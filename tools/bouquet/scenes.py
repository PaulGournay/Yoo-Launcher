"""Jardins composés : chaque plante a son pied, ses fleurs et son feuillage ; les grandes sont au fond, les petites devant."""
import math
import random

import lily
import meadow
import species

# Espèce : fonction de dessin, heures d'ouverture et de fermeture, part d'ouverture gardée une fois refermée, épi ou non.
# Les heures s'inspirent des habitudes de chaque fleur ; None pour une plante qui ne se referme pas.
KINDS = {
    'lys': (lily.head_points, 16.0, 10.0, 0.55, False),
    'rose': (species.rose, 7.5, 21.0, 0.6, False),
    'sunflower': (species.sunflower, 6.5, 20.5, 0.58, False),
    'poppy': (species.poppy, 6.0, 19.0, 0.42, False),
    'tulip': (species.tulip, 9.0, 19.0, 0.5, False),
    'daisy': (species.daisy, 8.0, 19.5, 0.42, False),
    'dahlia': (species.dahlia, 8.5, 21.5, 0.55, False),
    'cornflower': (meadow.cornflower, 5.5, 18.0, 0.45, False),
    'narcissus': (meadow.narcissus, 9.5, 20.0, 0.5, False),
    'muscari': (meadow.muscari, None, None, 1.0, True),
    'lavender': (meadow.lavender, None, None, 1.0, True),
    'wheat': (meadow.wheat, None, None, 1.0, True),
    'plume': (meadow.plume, None, None, 1.0, True),
    'gypsophila': (meadow.gypsophila, None, None, 1.0, True),
}
# Les sept bouquets d'une seule espèce.
BOUQUETS = dict(lys='lys', roses='rose', tournesols='sunflower', coquelicots='poppy', tulipes='tulip', marguerites='daisy', dahlias='dahlia')


def plant(kind, foot, blooms, leaf='tige', thick=7, foot_y=0.97, **more):
    """Une plante : son pied, puis ses fleurs (couleur, x, y, taille[, yaw, pitch])."""
    out = []
    for i, b in enumerate(blooms):
        mode, x, y, w = b[:4]
        yaw, pitch = b[4:6] if len(b) > 4 else (-46 * (x - 0.5) + (i * 23) % 30 - 15, 30 + (i * 11) % 14)
        if kind == 'tulip':
            pitch = 60 + (i * 5) % 12
        out.append(dict(kind=kind, mode=mode, x=x, y=y, w=w, yaw=yaw, pitch=pitch, roll=(i * 37 + int(foot * 90)) % 60 - 30, lag=(i * 0.13) % 0.26))
    return dict(kind=kind, foot=foot, foot_y=foot_y, blooms=out, leaf=leaf, thick=thick, **more)


def clump(kind, modes, x, y, w, n, dx, dy, leaf='herbe', thick=4, foot_y=0.97, spread=0.35, seed=0, **more):
    """Une touffe : n fleurs réparties en dôme autour de (x, y), sur des tiges qui partent d'un pied resserré."""
    r = random.Random(seed * 31 + int(x * 1000) + n)
    out = []
    for i in range(n):
        t = 0.0 if n == 1 else 2 * i / (n - 1) - 1
        px = x + dx * t + r.uniform(-0.2, 0.2) * dx / max(1, n / 3)
        py = y + dy * (0.75 * t * t + r.uniform(-0.55, 0.45) * (1 if i % 2 else -1))
        spike = KINDS[kind][4]
        out.append(dict(kind=kind, mode=modes[i % len(modes)], x=px, y=py, w=w * r.uniform(0.86, 1.12), yaw=r.uniform(-32, 32), pitch=(62 if kind == 'tulip' else 34) + r.uniform(-8, 12),
                        roll=(16 * t + r.uniform(-5, 5)) if spike else r.uniform(-30, 30), lag=r.uniform(0, 0.25)))
    order = sorted(out, key=lambda b: b['y'])
    return dict(kind=kind, foot=x, foot_y=foot_y, foot_dx=dx * spread, blooms=order, leaf=leaf, thick=thick, **more)


SCENES = {
    # Massifs : trois hauteurs, du fond vers le bord.
    'cure': dict(plants=[
        plant('lys', 0.47, [('white', 0.43, 0.10, 300, 18, 30), ('white', 0.60, 0.20, 270, -26, 32)], 'lance', 8),
        plant('rose', 0.13, [('pink', 0.12, 0.16, 250), ('pink', 0.26, 0.28, 230), ('pink', 0.07, 0.35, 200)], 'rosier', 7),
        plant('rose', 0.87, [('magenta', 0.86, 0.13, 260), ('magenta', 0.74, 0.31, 230), ('red', 0.94, 0.33, 210)], 'rosier', 7),
        clump('daisy', ['white'], 0.47, 0.42, 165, 5, 0.13, 0.07, 'fine', 5),
        plant('rose', 0.24, [('cream', 0.19, 0.49, 220), ('peach', 0.33, 0.57, 200)], 'rosier', 6),
        plant('rose', 0.77, [('cream', 0.72, 0.50, 220), ('peach', 0.87, 0.54, 200)], 'rosier', 6),
        clump('gypsophila', ['white'], 0.53, 0.66, 200, 2, 0.08, 0.02, 'fine', 3),
        clump('lavender', ['purple', 'blue'], 0.13, 0.78, 150, 9, 0.12, 0.06),
        clump('lavender', ['blue', 'purple'], 0.40, 0.81, 145, 8, 0.10, 0.05, seed=1),
        clump('lavender', ['purple', 'blue'], 0.84, 0.79, 150, 9, 0.12, 0.06, seed=2),
        clump('daisy', ['white', 'pink'], 0.63, 0.80, 120, 3, 0.07, 0.03, 'fine', 4),
    ]),
    'avril': dict(plants=[
        clump('tulip', ['purple', 'pink', 'red'], 0.24, 0.25, 290, 5, 0.19, 0.10, 'lames', 8),
        clump('tulip', ['pink', 'white', 'purple'], 0.75, 0.24, 290, 5, 0.20, 0.10, 'lames', 8, seed=1),
        clump('tulip', ['white', 'red'], 0.49, 0.41, 270, 4, 0.17, 0.05, 'lames', 8, seed=2),
        clump('tulip', ['purple', 'white'], 0.11, 0.47, 240, 2, 0.08, 0.04, 'lames', 7, seed=3),
        clump('tulip', ['pink', 'purple'], 0.89, 0.47, 240, 2, 0.08, 0.04, 'lames', 7, seed=4),
        clump('narcissus', ['yellow', 'white'], 0.21, 0.61, 175, 4, 0.14, 0.05, 'lames', 5),
        clump('narcissus', ['white', 'yellow'], 0.79, 0.61, 175, 4, 0.14, 0.05, 'lames', 5, seed=2),
        clump('narcissus', ['yellow'], 0.50, 0.56, 175, 3, 0.10, 0.04, 'lames', 5, seed=3),
        clump('muscari', ['blue', 'violet'], 0.10, 0.80, 140, 6, 0.09, 0.04),
        clump('muscari', ['blue'], 0.35, 0.81, 135, 7, 0.10, 0.04, seed=1),
        clump('muscari', ['violet', 'blue'], 0.62, 0.80, 140, 7, 0.10, 0.04, seed=2),
        clump('muscari', ['blue', 'violet'], 0.89, 0.81, 135, 6, 0.09, 0.04, seed=3),
    ]),
    'ete': dict(plants=[
        plant('sunflower', 0.52, [('rust', 0.51, 0.13, 330, 6, 34)], 'large', 11),
        plant('sunflower', 0.18, [('amber', 0.17, 0.17, 290, 26, 32)], 'large', 10),
        plant('sunflower', 0.86, [('gold', 0.84, 0.18, 290, -26, 34)], 'large', 10),
        clump('plume', ['gold', 'rose'], 0.34, 0.25, 210, 4, 0.06, 0.04, 'herbe', 4),
        clump('plume', ['rose', 'gold'], 0.68, 0.28, 210, 4, 0.06, 0.04, 'herbe', 4, seed=2),
        plant('dahlia', 0.28, [('coral', 0.27, 0.41, 250), ('coral', 0.10, 0.45, 210)], 'rosier', 7),
        plant('dahlia', 0.74, [('red', 0.73, 0.43, 250), ('red', 0.91, 0.45, 210)], 'rosier', 7),
        plant('dahlia', 0.50, [('yellow', 0.50, 0.50, 230)], 'rosier', 7),
        plant('dahlia', 0.17, [('red', 0.15, 0.66, 210), ('yellow', 0.33, 0.70, 180)], 'rosier', 6),
        plant('dahlia', 0.82, [('coral', 0.83, 0.67, 210), ('yellow', 0.67, 0.71, 180)], 'rosier', 6),
        clump('daisy', ['white'], 0.50, 0.79, 130, 4, 0.10, 0.03, 'fine', 4),
        clump('plume', ['gold'], 0.05, 0.84, 120, 3, 0.05, 0.02, seed=4),
        clump('plume', ['gold'], 0.95, 0.85, 120, 3, 0.05, 0.02, seed=5),
    ]),
    'blanc': dict(plants=[
        plant('lys', 0.22, [('white', 0.22, 0.13, 310, 28, 30), ('cream', 0.09, 0.29, 260, 38, 32)], 'lance', 8),
        plant('lys', 0.74, [('white', 0.72, 0.11, 320, -20, 30), ('white', 0.90, 0.26, 270, -40, 32)], 'lance', 8),
        clump('plume', ['silver'], 0.48, 0.17, 220, 4, 0.07, 0.04, 'herbe', 4),
        plant('rose', 0.36, [('cream', 0.34, 0.35, 240), ('cream', 0.20, 0.47, 210)], 'rosier', 7),
        plant('rose', 0.66, [('cream', 0.61, 0.36, 240), ('cream', 0.79, 0.46, 210)], 'rosier', 7),
        clump('gypsophila', ['white'], 0.48, 0.58, 210, 2, 0.09, 0.02, 'fine', 3),
        plant('dahlia', 0.14, [('white', 0.13, 0.65, 220)], 'rosier', 6),
        plant('dahlia', 0.88, [('white', 0.88, 0.64, 220)], 'rosier', 6),
        clump('daisy', ['white'], 0.33, 0.73, 140, 5, 0.11, 0.04, 'fine', 4),
        clump('daisy', ['white'], 0.69, 0.74, 140, 5, 0.11, 0.04, 'fine', 4, seed=3),
        clump('gypsophila', ['white'], 0.10, 0.84, 130, 2, 0.06, 0.01, 'fine', 3, seed=1),
        clump('gypsophila', ['white'], 0.90, 0.85, 130, 2, 0.06, 0.01, 'fine', 3, seed=2),
    ]),
    # Prairies : beaucoup de petites fleurs, sur toute la largeur.
    'champ': dict(plants=[
        clump('wheat', ['gold'], 0.14, 0.30, 190, 6, 0.14, 0.07, 'herbe', 4, spread=0.8),
        clump('wheat', ['gold'], 0.50, 0.26, 190, 7, 0.16, 0.07, 'herbe', 4, spread=0.8, seed=1),
        clump('wheat', ['gold'], 0.86, 0.30, 190, 6, 0.14, 0.07, 'herbe', 4, spread=0.8, seed=2),
        clump('poppy', ['red', 'coral'], 0.22, 0.32, 205, 3, 0.15, 0.08, 'fine', 4, spread=0.7),
        clump('poppy', ['red'], 0.70, 0.29, 205, 4, 0.22, 0.08, 'fine', 4, spread=0.7, seed=1),
        clump('daisy', ['white'], 0.45, 0.42, 135, 4, 0.16, 0.06, 'fine', 4, spread=0.7),
        clump('cornflower', ['blue', 'sky'], 0.17, 0.52, 135, 5, 0.14, 0.05, 'fine', 3, spread=0.7),
        clump('cornflower', ['blue'], 0.82, 0.51, 135, 5, 0.15, 0.05, 'fine', 3, spread=0.7, seed=1),
        clump('poppy', ['red', 'coral'], 0.49, 0.58, 190, 4, 0.22, 0.05, 'fine', 4, spread=0.7, seed=2),
        clump('daisy', ['white'], 0.18, 0.69, 125, 5, 0.15, 0.04, 'fine', 4, spread=0.7, seed=3),
        clump('daisy', ['white'], 0.80, 0.68, 125, 5, 0.16, 0.04, 'fine', 4, spread=0.7, seed=4),
        clump('cornflower', ['sky', 'blue'], 0.48, 0.74, 125, 5, 0.17, 0.04, 'fine', 3, spread=0.7, seed=5),
        clump('poppy', ['red'], 0.20, 0.82, 150, 3, 0.15, 0.02, 'fine', 4, spread=0.7, seed=6),
        clump('poppy', ['coral', 'red'], 0.78, 0.82, 150, 3, 0.15, 0.02, 'fine', 4, spread=0.7, seed=7),
    ]),
    'pastel': dict(plants=[
        clump('plume', ['rose', 'silver'], 0.18, 0.26, 210, 5, 0.15, 0.06, 'herbe', 4, spread=0.8),
        clump('plume', ['silver', 'rose'], 0.78, 0.24, 210, 6, 0.18, 0.06, 'herbe', 4, spread=0.8, seed=1),
        clump('poppy', ['pink', 'white'], 0.44, 0.23, 215, 4, 0.24, 0.08, 'fine', 4, spread=0.7),
        clump('cornflower', ['sky', 'pink'], 0.16, 0.42, 145, 4, 0.13, 0.05, 'fine', 3, spread=0.7),
        clump('cornflower', ['pink', 'sky'], 0.84, 0.42, 145, 4, 0.13, 0.05, 'fine', 3, spread=0.7, seed=1),
        clump('daisy', ['lilac', 'white'], 0.50, 0.47, 150, 5, 0.19, 0.05, 'fine', 4, spread=0.7),
        clump('gypsophila', ['pink', 'white'], 0.17, 0.62, 190, 2, 0.09, 0.02, 'fine', 3),
        clump('poppy', ['white', 'pink'], 0.74, 0.60, 185, 3, 0.18, 0.04, 'fine', 4, spread=0.7, seed=2),
        clump('lavender', ['blue', 'purple'], 0.44, 0.72, 150, 9, 0.17, 0.05, spread=0.7),
        clump('daisy', ['pink', 'white'], 0.15, 0.76, 130, 4, 0.12, 0.04, 'fine', 4, spread=0.7, seed=2),
        clump('daisy', ['white', 'lilac'], 0.80, 0.77, 130, 5, 0.15, 0.04, 'fine', 4, spread=0.7, seed=3),
        clump('gypsophila', ['white'], 0.50, 0.85, 130, 3, 0.14, 0.01, 'fine', 3, seed=4),
    ]),
    # Décors : un élément construit donne sa place à chaque plante.
    'muret': dict(wall=(0.37, 0.93), plants=[
        plant('rose', 0.09, [('red', 0.13, 0.27, 190), ('pink', 0.28, 0.31, 180), ('red', 0.05, 0.42, 170), ('red', 0.23, 0.46, 185), ('pink', 0.09, 0.57, 160), ('red', 0.38, 0.41, 150)], 'liane', 7),
        plant('rose', 0.93, [('pink', 0.86, 0.25, 190), ('red', 0.71, 0.32, 180), ('pink', 0.95, 0.40, 170), ('pink', 0.77, 0.47, 185), ('red', 0.92, 0.56, 160), ('pink', 0.61, 0.43, 150)], 'liane', 7),
        clump('daisy', ['white'], 0.50, 0.33, 105, 4, 0.10, 0.02, 'fine', 3, foot_y=0.385),
        clump('lavender', ['purple', 'blue'], 0.12, 0.76, 165, 9, 0.11, 0.06),
        clump('lavender', ['blue', 'purple'], 0.87, 0.77, 165, 9, 0.11, 0.06, seed=1),
        clump('daisy', ['white'], 0.37, 0.76, 145, 4, 0.10, 0.05, 'fine', 4),
        clump('daisy', ['white'], 0.64, 0.77, 145, 4, 0.10, 0.05, 'fine', 4, seed=1),
        clump('muscari', ['blue'], 0.50, 0.84, 130, 6, 0.09, 0.02, seed=2),
    ]),
    'terrasse': dict(can=(0.52, 0.89, 1.25), plants=[
        plant('rose', 0.50, [('peach', 0.42, 0.12, 250), ('cream', 0.59, 0.20, 240), ('peach', 0.45, 0.33, 220)], 'rosier', 7),
        plant('tulip', 0.20, [('red', 0.10, 0.27, 250), ('flame', 0.21, 0.20, 260), ('red', 0.32, 0.29, 250)], 'lames', 8, foot_y=0.62, foot_dx=0.05, pot=(0.21, 0.60, 0.92, 0.17)),
        plant('dahlia', 0.80, [('purple', 0.78, 0.23, 250), ('pink', 0.92, 0.34, 210), ('pink', 0.68, 0.38, 210)], 'rosier', 7, foot_y=0.64, foot_dx=0.03, pot=(0.80, 0.62, 0.93, 0.18)),
        plant('rose', 0.50, [('cream', 0.44, 0.52, 190), ('peach', 0.57, 0.47, 190)], 'rosier', 6),
        clump('lavender', ['purple', 'blue'], 0.06, 0.82, 130, 5, 0.05, 0.03),
        clump('daisy', ['white'], 0.35, 0.85, 105, 3, 0.05, 0.02, 'fine', 4),
        clump('lavender', ['blue', 'purple'], 0.95, 0.83, 130, 5, 0.05, 0.03, seed=2),
    ]),
}
