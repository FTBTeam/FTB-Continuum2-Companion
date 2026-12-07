---
navigation:
  title: Firepit
  icon: continuum2:firepit
  position: 1
  parent: index.md
item_ids:
  - continuum2:firepit
---
# <Color id="light_purple">Firepit</Color>

<Column alignItems="center" fullWidth={true}>
  <BlockImage id="firepit" scale="2"/>
  <ItemImage id="minecraft:flint_and_steel" scale="1.5"/>
</Column>

The Firepit sits on top of a closed chamber. The spaces inside the chamber, directly under the Firepit, are where the blocks you want fired go: logs, sand, clay and the rest. Different blocks can share one chamber, and empty spaces are ignored.

For a visual comparison of every supported structure size, see [Firepit Sizes](firepit_sizes.md).

<GameScene zoom="2" background="#202020" interactive={true}>
  <Block id="minecraft:bricks" x="0" y="0" z="0"/><Block id="minecraft:bricks" x="1" y="0" z="0"/><Block id="minecraft:bricks" x="2" y="0" z="0"/>
  <Block id="minecraft:bricks" x="0" y="0" z="1"/><Block id="minecraft:bricks" x="1" y="0" z="1"/><Block id="minecraft:bricks" x="2" y="0" z="1"/>
  <Block id="minecraft:bricks" x="0" y="0" z="2"/><Block id="minecraft:bricks" x="1" y="0" z="2"/><Block id="minecraft:bricks" x="2" y="0" z="2"/>
  <Block id="minecraft:dirt" x="0" y="1" z="0"/><Block id="minecraft:dirt" x="1" y="1" z="0"/><Block id="minecraft:dirt" x="2" y="1" z="0"/>
  <Block id="minecraft:dirt" x="0" y="1" z="1"/><Block id="minecraft:oak_log" x="1" y="1" z="1"/><Block id="minecraft:dirt" x="2" y="1" z="1"/>
  <Block id="minecraft:dirt" x="0" y="1" z="2"/><Block id="minecraft:dirt" x="1" y="1" z="2"/><Block id="minecraft:dirt" x="2" y="1" z="2"/>
  <Block id="continuum2:firepit" x="1" y="2" z="1"/>
  <IsometricCamera yaw="225" pitch="30"/>
  <BoxAnnotation min="0 0 0" max="3 1 3" color="#00ff00">
    Floor: Bricks
  </BoxAnnotation>
  <BlockAnnotation x="0" y="1" z="0" color="#ffd700">
    Wall: Bricks, Dirt or Grass Blocks around the chamber
  </BlockAnnotation>
  <BlockAnnotation x="1" y="1" z="1" color="#ff9900">
    Chamber: put the block to fire here, under the Firepit
  </BlockAnnotation>
  <BlockAnnotation x="1" y="2" z="1" color="#ff0000">
    Place the Firepit here
  </BlockAnnotation>
</GameScene>

***
## <Color id="gold">Building the chamber</Color>

The Firepit supports independent width, depth, and height dimensions from 3 through 9. For example, 3x5x9 is valid and provides a 1x3x7 input volume.

The bottom layer is a complete square of blocks in the `continuum2:firepit_floor` block tag. Above it, build the outer perimeter using blocks in the `continuum2:firepit_hull` block tag. The Firepit sits in the center of the top layer, surrounded by hull blocks.

The Firepit is anchored at the top-layer center. For even widths or depths, the structure uses offsets from `-floor(dimension / 2)` through `-floor(dimension / 2) + dimension - 1`, which gives the even footprint a consistent one-block directional bias.

***
## <Color id="gold">Adding inputs</Color>

Place any blocks that have a matching Firepit recipe in the input area. Air is allowed, so the chamber does not need to be full. Every occupied position must have a matching recipe.

Recipes are data driven. Each recipe contains an ingredient item or item tag and one placeable block result. Add recipes under `data/continuum2/recipe/` with the `continuum2:firepit` recipe type.

***
## <Color id="gold">Starting the process</Color>

Use an item from the `continuum2:firepit_ignitors` item tag on the Firepit. The default ignitors are <ItemLink id="minecraft:flint_and_steel"/>, <ItemLink id="horsepowered:flint_and_tinder"/> and <ItemLink id="cognition:flint_and_cognitive_alloy"/>.

Processing time is `base_duration + additional_block_time × (occupied blocks - 1)` (1200 + 100 × the additional occupied block count by default), rounded down to the nearest 50 ticks. Air positions are ignored. Processing is cancelled if the floor, hull, Firepit, or any occupied input position becomes invalid.

