#!/usr/bin/env python3
"""Reject per-frame allocation on changed lines of hot methods (docs/DEVELOPMENT.md, "Particles and the allocation guard").

Hot methods are those named update*, render*, draw* and the ones listed in HOT_METHODS (helpers the scanner cannot
discover by name). The check runs on CHANGED lines against --base (default HEAD; origin/main includes committed PR
changes), so existing code needs no baseline; --all prints every hit in the tree, which is how the audit table in the
plan is regenerated. It is a net for new code: the runtime AllocationBudgetTest is what proves a path clean.

It does not follow calls, has no types (varargs and boxing are invisible), and flags a lambda in a hot method without
knowing whether it captures. Every ALLOWED entry states what the excluded code carries.
"""
import argparse
import json
from pathlib import Path
import re
import subprocess
import sys

import git_base

ROOT = Path(__file__).resolve().parents[1]
BASE = 'core/src/main/java/com/jlogicsoftware/kimeria/'
SOURCE_PATHS = ('core/src/main/java',)

HOT_NAME = re.compile(r'^(?:update|render|draw)')
# Helpers called from a hot method that the name rule cannot find: (file, method) -> why it is per-frame.
HOT_METHODS = {
    ('effects/RainFx.java', 'fill'): 'called from RainFx.draw for every drop in every frame',
    ('effects/RainFx.java', 'again'): 'called from RainFx.update when a drop starts again (writes the fixed arrays)',
    ('world/RainGround.java', 'landing'): 'called from RainFx.update for every near drop in every frame',
    ('world/RainGround.java', 'meet'): 'called from RainGround.landing for every block, bog, hummock and monster of the room',
    ('world/RainGround.java', 'wet'): 'called from RainFx.update when a drop lands',
    ('effects/SoftGlowFx.java', 'carry'): 'called every frame by HealerDialogueView while the paper fairy is on the page (shifts the fixed pools, then places)',
    ('effects/KimeriaParticleSystem.java', 'shiftOrbits'): 'called every frame through SoftGlowFx.carry (an index loop over the fixed arrays)',
    ('effects/MeltFx.java', 'melt'): 'called from HealerDialogueView.update as the elixir is lifted (three bursts of eight sparks from the fixed pool)',
    ('entity/enemy/Frog.java', 'lookAhead'): 'called from Frog.updateEnemy at a landing',
    ('entity/enemy/Frog.java', 'settleAt'): 'called from Frog.updateEnemy at a landing',
    ('entity/enemy/Frog.java', 'sit'): 'called from Frog.updateEnemy every frame of a rest',
    ('entity/enemy/Frog.java', 'hop'): 'called from Frog.updateEnemy every frame of a leap',
    ('entity/enemy/Frog.java', 'gape'): 'called from Frog.updateEnemy as the tongue is due',
    ('entity/enemy/Frog.java', 'windup'): 'called from Frog.updateEnemy every frame of the wind-up',
    ('entity/enemy/Frog.java', 'lash'): 'called from Frog.updateEnemy every frame of the tongue',
    ('entity/enemy/Frog.java', 'sees'): 'called from Frog.updateEnemy at rest',
    ('entity/enemy/Frog.java', 'tongueInto'): 'called from Frog while the tongue is out (writes a kept rectangle)',
    ('entity/enemy/Leech.java', 'findPost'): 'called from Leech.updateEnemy until its hummock is found',
    ('entity/enemy/Leech.java', 'place'): 'called from Leech.updateEnemy every frame',
    ('entity/enemy/Leech.java', 'set'): 'called from Leech.place every frame',
    ('entity/enemy/Leech.java', 'isOut'): 'called from Leech.updateEnemy and the hit tests',
    ('world/WaterStir.java', 'strike'): 'called from WaterStir.update for the hero and every monster in every frame',
    ('world/WaterStir.java', 'wave'): 'called from WaterStir.update when the water is struck (an index loop over the decor)',
    ('world/WaterStir.java', 'floating'): 'called from WaterStir.update every frame',
    ('entity/objects/Decor.java', 'rock'): 'called from WaterStir.wave',
    ('effects/EnvironmentFx.java', 'cattailDown'): 'called from Level.updateDecor when a cattail is shaken (six specks into the fixed pool)',
    ('entity/Watch.java', 'tick'): 'called every frame by Owl and Crystal (clock, look and a sight trace of fixed steps; Magpie.sees traces with clearLine, D311)',
    ('entity/Watch.java', 'fade'): 'called every frame by Owl and Crystal (clock, look and a sight trace of fixed steps; Magpie.sees traces with clearLine, D311)',
    ('entity/Watch.java', 'look'): 'called every frame by Owl and Crystal (clock, look and a sight trace of fixed steps; Magpie.sees traces with clearLine, D311)',
    ('entity/Watch.java', 'inRange'): 'called every frame by Owl and Crystal (clock, look and a sight trace of fixed steps; Magpie.sees traces with clearLine, D311)',
    ('entity/Watch.java', 'sees'): 'called every frame by Owl and Crystal (clock, look and a sight trace of fixed steps; Magpie.sees traces with clearLine, D311)',
    ('entity/Watch.java', 'clearLine'): 'called every frame by Owl and Crystal (clock, look and a sight trace of fixed steps; Magpie.sees traces with clearLine, D311)',
    ('entity/Watch.java', 'steps'): 'called every frame by Owl and Crystal (clock, look and a sight trace of fixed steps; Magpie.sees traces with clearLine, D311)',
    ('entity/Watch.java', 'probeAt'): 'called every frame by Owl and Crystal (clock, look and a sight trace of fixed steps; Magpie.sees traces with clearLine, D311)',
    ('entity/objects/Crystal.java', 'heroPresent'): 'called from Crystal.update or render, at a shot or at a break (#1165, D311)',
    ('entity/objects/Crystal.java', 'watchOver'): 'called from Crystal.update or render, at a shot or at a break (#1165, D311)',
    ('entity/objects/Crystal.java', 'shoot'): 'called from Crystal.update or render, at a shot or at a break (#1165, D311)',
    ('entity/objects/Crystal.java', 'flyInSteps'): 'called from Crystal.update or render, at a shot or at a break (#1165, D311)',
    ('entity/objects/Crystal.java', 'fly'): 'called from Crystal.update or render, at a shot or at a break (#1165, D311)',
    ('entity/objects/Crystal.java', 'box'): 'called from Crystal.update or render, at a shot or at a break (#1165, D311)',
    ('entity/objects/Crystal.java', 'burst'): 'called from Crystal.update or render, at a shot or at a break (#1165, D311)',
    ('entity/objects/Crystal.java', 'scatter'): 'called from Crystal.update or render, at a shot or at a break (#1165, D311)',
    ('entity/objects/Crystal.java', 'frameIndex'): 'called from Crystal.update or render, at a shot or at a break (#1165, D311)',
    ('entity/enemy/Enemy.java', 'warningSeconds'): 'called from each monster\'s commit and notice-to-wind-up step, inside the per-frame updates (#977)',
    ('entity/enemy/Enemy.java', 'clampToRange'): 'called from the Spider and Wolf updates every frame it moves (#977)',
    ('entity/enemy/Enemy.java', 'stepAt'): 'called from each monster\'s notice every frame of its notice (#977)',
    ('entity/enemy/FallenEnemy.java', 'bodyBox'): 'called from RemainsEnemy.floorY, centreX and remainsInto every frame the body lies (D101, #977)',
    ('entity/enemy/FallenEnemy.java', 'ignite'): 'called from RemainsEnemy.burnUp when a fire reaches the body (D101, #977)',
    ('entity/enemy/RemainsEnemy.java', 'crumble'): 'called from the Player, Fireball and Carryable updates when a weapon reaches the body (D101, #977)',
    ('entity/enemy/RemainsEnemy.java', 'bodyBox'): 'called from floorY, centreX and remainsInto every frame the body lies (D101, #977)',
    ('entity/enemy/RemainsEnemy.java', 'remainsInto'): 'called from RemainsEnemy.lie, centreX and the weapon loops every frame the body lies (D101, #977)',
    ('entity/enemy/RemainsEnemy.java', 'charAt'): 'called from BodyEnemy.charTint and FallenEnemy.render every frame the body is drawn (D101, #977)',
    ('entity/enemy/BodyEnemy.java', 'ignite'): 'called from RemainsEnemy.burnUp when a fire reaches the body (D101, #977)',
    ('entity/enemy/FallenEnemy.java', 'bodyFrame'): 'called from FallenEnemy.render every frame the body is drawn',
    ('physics/CollideBody.java', 'overlapsSolidAt'): 'called from checkVerticalCollisions for every falling platform the body touches, every frame',
    ('physics/CollideBody.java', 'checkVerticalCollisions'): 'called from every actor update',
    ('physics/CollideBody.java', 'leaveSolid'): 'called from checkVerticalCollisions for every solid block the body overlaps, every frame (#600)',
    ('physics/CollideBody.java', 'overlapsSolid'): 'called from overlapsSolidAt, and from leaveSolid for a body deeper in a block than one step explains (#600)',
    ('effects/Torch.java', 'spawnCore'): 'called from update every 0.04 to 0.16 s',
    ('effects/Torch.java', 'spawnEmbers'): 'called from update every 0.15 to 0.35 s',
    ('effects/Torch.java', 'spawnSparkles'): 'called from update every 0.08 to 0.26 s',
    ('effects/Torch.java', 'spawnSmoke'): 'called from update every 0.3 to 0.8 s',
    ('effects/BossFx.java', 'firePops'): 'called from BossFx.update, which fires the head-stomp blast\'s pops (D204)',
    ('effects/BossFx.java', 'blob'): 'called from BossFx.update, which fires the head-stomp blast\'s pops (D204)',
    ('effects/BossFx.java', 'spark'): 'called from BossFx.update, which fires the head-stomp blast\'s pops (D204)',
    ('effects/BossFx.java', 'chunk'): 'called from BossFx.update, which fires the head-stomp blast\'s pops (D204)',
    ('effects/BossFx.java', 'approach'): 'called from BossFx.update, which fires the head-stomp blast\'s pops (D204)',
    ('effects/BossFx.java', 'reachAlong'): 'called from BossFx.update, which fires the head-stomp blast\'s pops (D204)',
    ('effects/BossFx.java', 'arcInside'): 'called from BossFx.update, which fires the head-stomp blast\'s pops (D204)',
    ('effects/BossFx.java', 'roll'): 'called from BossFx.update, which fires the head-stomp blast\'s pops (D204)',
    ('effects/BossFx.java', 'fitX'): 'called from BossFx.update, which fires the head-stomp blast\'s pops (D204)',
    ('effects/BossFx.java', 'fitY'): 'called from BossFx.update, which fires the head-stomp blast\'s pops (D204)',
    ('effects/TwoPoolFx.java', 'range'): 'called from every effect class\'s spawn helper inside the per-frame updates, and from BossFx.update, which fires the head-stomp blast\'s pops (D204)',
    ('effects/TwoPoolFx.java', 'poof'): 'called from the poof of every monster, inside the per-frame updates',
    ('effects/TwoPoolFx.java', 'fall'): 'called from the poof of every monster, inside the per-frame updates',
    ('effects/TwoPoolFx.java', 'dust'): 'called from the bite of the wolf and the spider and the crumble of every body, inside the per-frame updates',
    ('effects/TwoPoolFx.java', 'steamUp'): 'called from Snail.breakApart and Magpie.breakApart when fire takes the gob or the cone',
    ('effects/EnvironmentFx.java', 'emitGrit'): 'called from update while a grit burst is emitting',
    ('effects/EnvironmentFx.java', 'dustPuff'): 'called from Player.playerJump, which runs inside the player update',
    ('effects/EnvironmentFx.java', 'ceilingGrit'): 'called from Level.activateTrigger inside the player update',
    ('effects/EnvironmentFx.java', 'rise'): 'called from EnvironmentFx.dustPuff, landingPuff and the stone and branch impacts, inside the player and trap updates',
    ('effects/EnvironmentFx.java', 'chips'): 'called from EnvironmentFx.stoneImpact and branchImpact, in the frame a stone or branch lands',
    ('effects/EnvironmentFx.java', 'debris'): 'called from EnvironmentFx.stoneImpact and branchImpact, in the frame a stone or branch lands',
    ('effects/EnvironmentFx.java', 'branchImpact'): 'called from FallingTrap.update through its onImpact callback, in the frame a branch lands (#443)',
    ('effects/EnvironmentFx.java', 'stoneImpact'): 'called from FallingTrap.update through its onImpact callback, in the frame a stone lands (#347)',
    ('effects/EnvironmentFx.java', 'mireDrops'): 'called from MireCues.update and tornFree as the hero goes into the mire and leaves it (#782)',
    ('effects/EnvironmentFx.java', 'mireBubbles'): 'called from MireCues.update at three depths of the hero in the mire (#782)',
    ('world/MireCues.java', 'sink'): 'called from MireCues.update at three depths of the hero in the mire (#782)',
    ('world/MireCues.java', 'tornFree'): 'called from Player.playerJump, which runs inside the player update (#782)',
    ('world/MireCues.java', 'holds'): 'called from Player.playerJump and landingPuff, inside the player update (#782)',
    ('world/MireCues.java', 'pool'): 'called from MireCues.update in every frame (#782)',
    ('world/BlackWater.java', 'taking'): 'called from Player.checkGameplayOverlaps in every frame (D359)',
    ('world/BlackWater.java', 'holdPosts'): 'called from BlackWater.update while he drowns (D359)',
    ('entity/player/Drowning.java', 'depth'): 'called from Player.sinkInWater while he drowns (D359)',
    ('entity/player/Player.java', 'sinkInWater'): 'called from Player.handleRespawnPhase while he drowns (D359)',
    ('effects/EnvironmentFx.java', 'waterDrops'): 'called from BlackWater.update as the water takes him (D359)',
    ('effects/EnvironmentFx.java', 'waterBubble'): 'called from BlackWater.update after he went under (D359)',
    ('effects/EnvironmentFx.java', 'patch'): 'called from EnvironmentFx.waterBubble (D359)',
    ('world/RoomGround.java', 'quickSandAt'): 'called from MireCues.update in every frame (#782)',
    ('effects/EnvironmentFx.java', 'thornSpecks'): 'called from TrapCues.thornSprung, inside ThornTrap.update, in the frame a thorn root turns lethal (#446)',
    ('world/TrapCues.java', 'thornSprung'): 'called from ThornTrap.update through its onSpring callback, in the frame a thorn trap turns lethal (#446)',
    ('world/TrapCues.java', 'explosiveBlast'): 'called from ExplosiveTrap.update through its onBlast callback, in the detonation frame (#448)',
    ('world/TrapCues.java', 'play'): 'called from every beat of a trap, inside the per-frame updates (#977)',
    ('world/TrapCues.java', 'heard'): 'called from every beat of a trap that is heard only on the screen, inside the per-frame updates (#977)',
    ('world/TrapCues.java', 'platformGaveWay'): 'called from FallingPlatform.update through its onGiveWay callback, in the frame it drops (#444)',
    ('world/TrapCues.java', 'crustGaveWay'): 'called from FallingPlatform.update through its onGiveWay callback, in the frame a piece of crust drops (#1267)',
    ('effects/EnvironmentFx.java', 'crumbs'): 'called from TrapCues.crustGaveWay (#1267)',
    ('world/TrapCues.java', 'carried'): 'called from TrapCues.crustGaveWay (#1267)',
    ('effects/EnvironmentFx.java', 'pick'): 'called from every spawner of EnvironmentFx that draws a colour (#1267)',
    ('effects/EnvironmentFx.java', 'speck'): 'called from every spawner of grit in EnvironmentFx (#1267)',
    ('effects/EnvironmentFx.java', 'shards'): 'called from EnvironmentFx.splinters and crumbs (#444, #1267)',
    ('world/TrapCues.java', 'crustCracked'): 'called from FallingPlatform.collideWithActor through its onWarning callback, in the frame he treads on a piece of crust (#1267)',
    ('world/TrapCues.java', 'tripped'): 'called from DeadfallTrap.update in the frame its vine is tripped (#977)',
    ('world/TrapCues.java', 'caught'): 'called from DeadfallTrap.update in the frame its log is caught (#977)',
    ('world/TrapCues.java', 'warned'): 'called from RollingTrunk.update and BrambleChase.update as the warning starts (#977)',
    ('world/TrapCues.java', 'released'): 'called from RollingTrunk.update in the frame the trunk starts to roll (#977)',
    ('world/TrapCues.java', 'rumbled'): 'called from RollingTrunk.update again and again while the trunk rolls (#977)',
    ('world/TrapCues.java', 'broke'): 'called from RollingTrunk.update in the frame the trunk breaks (#977)',
    ('world/TrapCues.java', 'crept'): 'called from BrambleChase.update at every step of its creep (#977)',
    ('world/TrapCues.java', 'lashed'): 'called from BrambleChase.update in the frame it takes the hero (#977)',
    ('world/TrapCues.java', 'stoneLanded'): 'called from FallingTrap.update through its onImpact callback, in the frame a stone lands (#347)',
    ('world/TrapCues.java', 'branchLanded'): 'called from FallingTrap.update through its onImpact callback, in the frame a branch lands (#443)',
    ('entity/objects/RhythmProps.java', 'cycle'): 'called from the update and render of the puffball, the bramble, the hive and the fissure every frame (#977)',
    ('world/RoomFx.java', 'shakeAfterBlast'): 'called from TrapCues.explosiveBlast, the Bomb blast callback and both beetles\' burst, inside the per-frame updates (#448)',
    ('entity/objects/ExplosiveTrap.java', 'blastBoxInto'): 'called from ExplosiveTrap.update at detonation and from render every frame of the blast (#448)',
    ('entity/objects/ExplosiveTrap.java', 'blastBoxOf'): 'called from ExplosiveTrap.blastBoxInto',
    ('effects/PuffballFx.java', 'release'): 'called from Puffball.update in the frame a cloud starts (#558)',
    ('effects/PuffballFx.java', 'leak'): 'called from PuffballFx.update every 0.06 s of the swell\'s second half (#558)',
    ('effects/PuffballFx.java', 'spore'): 'called from PuffballFx.update and release while the cloud is lethal (#558)',
    ('effects/PuffballFx.java', 'puff'): 'called from PuffballFx.update and release while the cloud is lethal (#558)',
    ('effects/CrownGlintFx.java', 'spawn'): 'called from CrownGlintFx.update for every leaf spot the gust front crosses (#593)',
    ('effects/CrownGlintFx.java', 'excluded'): 'called from CrownGlintFx.spawn, from update (#593)',
    ('effects/CrownGlintFx.java', 'salt'): 'called from CrownGlintFx.spawn, from update (#593)',
    ('effects/KimeriaParticleSystem.java', 'spawnGlint'): 'called from CrownGlintFx.spawn, from update (#593)',
    ('world/Wind.java', 'between'): 'called from Wind.update when a gust starts (#593)',
    ('world/Wind.java', 'frontX'): 'called from CrownGlintFx.update for every leaf spot, every frame of a gust (#593)',
    ('world/Wind.java', 'strength'): 'called from CrownGlintFx.update for every crossed spot (#593)',
    ('world/Wind.java', 'hash'): 'called from Wind.update and CrownGlintFx.spawn (#593)',
    ('world/Wind.java', 'mix'): 'called from Wind.hash (#593)',
    ('world/Level.java', 'placeGlintLayer'): 'called from Level.updateWind every frame in a windy room (#593)',
    ('world/Level.java', 'afterLayer'): 'called from ParallaxRenderer.renderBack after every scenery layer, every frame (#593)',
    ('world/ParallaxRenderer.java', 'layerBaseX'): 'called from renderBack and Level.placeGlintLayer every frame (#593)',
    ('world/ParallaxRenderer.java', 'layerBaseY'): 'called from renderBack and Level.placeGlintLayer every frame (#593)',
    ('effects/LeafFx.java', 'spawn'): 'called from LeafFx.update whenever the room is below its leaf count (#473)',
    ('effects/LeafFx.java', 'avoided'): 'called from LeafFx.spawn, from update (#473)',
    ('entity/enemy/FlyingBeetle.java', 'patrol'): 'called from FlyingBeetle.updateEnemy every frame (#330)',
    ('entity/enemy/FlyingBeetle.java', 'followRoute'): 'called from FlyingBeetle.patrol and chase every frame (D146)',
    ('entity/enemy/FlyingBeetle.java', 'routeBottom'): 'called from FlyingBeetle.followRoute every frame; the load check calls it too',
    ('entity/enemy/FlyingBeetle.java', 'chase'): 'called from FlyingBeetle.updateEnemy every frame of the chase',
    ('entity/enemy/FlyingBeetle.java', 'tryCommit'): 'called from FlyingBeetle.chase every frame',
    ('entity/enemy/FlyingBeetle.java', 'clearShare'): 'called from FlyingBeetle.tryCommit and dive every frame',
    ('entity/enemy/FlyingBeetle.java', 'windup'): 'called from FlyingBeetle.updateEnemy every frame of the wind-up',
    ('entity/enemy/FlyingBeetle.java', 'dive'): 'called from FlyingBeetle.updateEnemy every frame of the dive',
    ('entity/enemy/FlyingBeetle.java', 'burst'): 'called from FlyingBeetle.dive, hitBySword and a stomp, inside the per-frame updates',
    ('entity/enemy/FlyingBeetle.java', 'burstFloor'): 'called from FlyingBeetle.burst and blastBoundsInto inside the per-frame updates',
    ('entity/enemy/FlyingBeetle.java', 'blastBoundsInto'): 'the burst\'s bounds, read by tests each frame; kept allocation-free for any per-frame caller',
    ('entity/enemy/FlyingBeetle.java', 'reaches'): 'called from FlyingBeetle.burst inside the per-frame update (D148)',
    ('effects/BeetleFx.java', 'onSurface'): 'called from BeetleFx.burstAt and FlyingBeetle.reaches inside the per-frame updates',
    ('effects/BeetleFx.java', 'inside'): 'called from BeetleFx.burst, burstAt and domeBurst for nearly every particle',
    ('entity/enemy/FlyingBeetle.java', 'beatWings'): 'called from FlyingBeetle.patrol and chase every frame',
    ('entity/enemy/BodyEnemy.java', 'enter'): 'called on every state change of every monster, inside the per-frame updates (#977)',
    ('entity/enemy/BodyEnemy.java', 'entered'): 'called from BodyEnemy.enter on every state change, inside the per-frame updates (#977)',
    ('entity/enemy/Beetle.java', 'entered'): 'called from BodyEnemy.enter on every state change, inside the per-frame updates (#977)',
    ('entity/enemy/FlyingBeetle.java', 'entered'): 'called from BodyEnemy.enter on every state change, inside the per-frame updates (#977)',
    ('entity/enemy/Hedgehog.java', 'entered'): 'called from BodyEnemy.enter on every state change, inside the per-frame updates (#977)',
    ('entity/enemy/Snail.java', 'entered'): 'called from BodyEnemy.enter on every state change, inside the per-frame updates (#977)',
    ('entity/enemy/Spider.java', 'entered'): 'called from BodyEnemy.enter on every state change, inside the per-frame updates (#977)',
    ('entity/enemy/Wolf.java', 'entered'): 'called from BodyEnemy.enter on every state change, inside the per-frame updates (#977)',
    ('entity/enemy/RemainsEnemy.java', 'heroPresent'): 'called from every monster\'s update (its hearing, sight and strike checks) and from RemainsEnemy.lie, every frame (D101, #977)',
    ('entity/enemy/RemainsEnemy.java', 'centreX'): 'called from RemainsEnemy.burn, crumble and burnUp, and by the weapon loops that reach the body (D101, #977)',
    ('entity/enemy/RemainsEnemy.java', 'floorY'): 'called from RemainsEnemy.burn, crumble and burnUp, and by the weapon loops that reach the body (D101, #977)',
    ('entity/enemy/BodyEnemy.java', 'calmAtSpawn'): 'called from the revisit of a monster left behind, as its room is entered (#977)',
    ('entity/enemy/BodyEnemy.java', 'faceHero'): 'called from each monster\'s chase, watch and notice every frame (#977)',
    ('entity/enemy/BodyEnemy.java', 'startNotice'): 'called from each monster\'s patrol the frame it notices the hero, inside the per-frame updates (#977)',
    ('entity/enemy/BodyEnemy.java', 'noticeOver'): 'called from each monster\'s updateEnemy every frame of its notice (#977)',
    ('entity/enemy/BodyEnemy.java', 'startWarning'): 'called from each monster\'s commit, inside the per-frame updates (#977)',
    ('entity/enemy/BodyEnemy.java', 'warningLeft'): 'called from each monster\'s warningRemaining, read every frame of its wind-up (#977)',
    ('entity/enemy/BodyEnemy.java', 'atRangeEnd'): 'called from each patrol every frame (#977)',
    ('entity/enemy/BodyEnemy.java', 'turnBack'): 'called from each patrol at a range end, inside the per-frame updates (#977)',
    ('entity/enemy/BodyEnemy.java', 'landBite'): 'called from the Spider and Wolf updateEnemy every frame (#977)',
    ('entity/enemy/BodyEnemy.java', 'animateWalk'): 'called from each patrol and chase every frame (#977)',
    ('entity/enemy/BodyEnemy.java', 'walkOn'): 'called from each patrol every frame (#977)',
    ('entity/enemy/BodyEnemy.java', 'walkInRange'): 'called from each ground monster\'s updateEnemy every frame (#977)',
    ('entity/enemy/BodyEnemy.java', 'collidedWithActor'): 'called from the actor, Fireball and Carryable updates every frame something touches the monster (#977)',
    ('entity/enemy/BodyEnemy.java', 'setDefeated'): 'called from each monster\'s kill, inside the per-frame combat updates (#977)',
    ('entity/enemy/Magpie.java', 'turnToHero'): 'called from the Magpie updates every frame it looks at the hero',
    ('entity/enemy/Owl.java', 'turnToHero'): 'called from the Owl updates every frame it looks at the hero',
    ('entity/enemy/Spider.java', 'turnToHero'): 'called from the Spider updates every frame it looks at the hero',
    ('entity/enemy/FlyingBeetle.java', 'setDefeated'): 'called from the FlyingBeetle kill, inside the per-frame combat updates (D101, #977)',
    ('entity/enemy/Hedgehog.java', 'setDefeated'): 'called from the Hedgehog kill, inside the per-frame combat updates (D101, #977)',
    ('entity/enemy/Magpie.java', 'setDefeated'): 'called from the Magpie kill, inside the per-frame combat updates (D101, #977)',
    ('entity/enemy/Owl.java', 'setDefeated'): 'called from the Owl kill, inside the per-frame combat updates (D101, #977)',
    ('entity/enemy/Snail.java', 'setDefeated'): 'called from the Snail kill, inside the per-frame combat updates (D101, #977)',
    ('entity/enemy/Spider.java', 'setDefeated'): 'called from the Spider kill, inside the per-frame combat updates (D101, #977)',
    ('entity/enemy/Wolf.java', 'setDefeated'): 'called from the Wolf kill, inside the per-frame combat updates (D101, #977)',
    ('entity/enemy/BodyEnemy.java', 'updateBody'): 'called from each monster\'s update every frame it is dead or burning (D101, #977)',
    ('entity/enemy/BodyEnemy.java', 'startBody'): 'called from each monster\'s kill, inside the per-frame combat updates (D101, #977)',
    ('entity/enemy/BodyEnemy.java', 'poof'): 'called from BodyEnemy.updateBody once the poof is due, and from crumble and burnUp (D101, #977)',
    ('entity/enemy/RemainsEnemy.java', 'fall'): 'called from BodyEnemy.updateBody and FallenEnemy.update every frame of the body (D101, #977)',
    ('entity/enemy/RemainsEnemy.java', 'holdOn'): 'called from RemainsEnemy.lie every frame the body lies (#1055)',
    ('entity/enemy/RemainsEnemy.java', 'inTheAir'): 'called from RemainsEnemy.holdOn every frame the body falls (#1055)',
    ('entity/enemy/RemainsEnemy.java', 'towards'): 'called from RemainsEnemy.holdOn every frame the body lies (#1055)',
    ('entity/enemy/RemainsEnemy.java', 'pushed'): 'called from RemainsEnemy.lie when an actor comes near (#1055)',
    ('entity/enemy/RemainsEnemy.java', 'lie'): 'called from BodyEnemy.updateBody and FallenEnemy.update every frame the body lies (D101, #977)',
    ('entity/enemy/RemainsEnemy.java', 'grownBox'): 'called from RemainsEnemy.lie every frame the body lies (D101, #977)',
    ('entity/enemy/RemainsEnemy.java', 'stompedOn'): 'called from RemainsEnemy.lie every frame the body lies (D101, #977)',
    ('entity/enemy/RemainsEnemy.java', 'heroDirection'): 'called from RemainsEnemy.lie when the hero comes near (D101, #977)',
    ('entity/enemy/RemainsEnemy.java', 'burn'): 'called from BodyEnemy.updateBody and FallenEnemy.update every frame the body burns (D101, #977)',
    ('entity/enemy/BodyEnemy.java', 'charTint'): 'called from BodyEnemy.renderBody every frame the body is drawn (D101, #977)',
    ('entity/enemy/BodyEnemy.java', 'crumble'): 'called from the Player, Fireball and Carryable updates when a weapon reaches the body (D101, #977)',
    ('entity/enemy/RemainsEnemy.java', 'burnUp'): 'called from the Fireball and Carryable updates when a fire reaches the body (D101, #977)',
    ('entity/enemy/BodyEnemy.java', 'flipLift'): 'called from the drawBody of each monster that flips onto its back, every frame the body is drawn (D101, #977)',
    ('entity/enemy/BodyEnemy.java', 'bodyFade'): 'called from BodyEnemy.renderBody every frame the body is drawn (D101, #977)',
    ('entity/enemy/BodyEnemy.java', 'fadeClock'): 'called from BodyEnemy.bodyFade every frame the body is drawn (D101, #977)',
    ('entity/enemy/RemainsEnemy.java', 'settle'): 'called from RemainsEnemy.fall every frame the body falls (#977)',
    ('entity/enemy/BodyEnemy.java', 'beforeFall'): 'called from BodyEnemy.updateBody every frame of the body (#977)',
    ('entity/enemy/Spider.java', 'beforeFall'): 'called from BodyEnemy.updateBody every frame of the body (#977)',
    ('entity/enemy/RemainsEnemy.java', 'finish'): 'called from RemainsEnemy.fall, burn and crumble (#977)',
    ('entity/enemy/Beetle.java', 'drawPoof'): 'called from BodyEnemy.poof, inside the per-frame updates (#977)',
    ('entity/enemy/Hedgehog.java', 'drawPoof'): 'called from BodyEnemy.poof, inside the per-frame updates (#977)',
    ('entity/enemy/Snail.java', 'drawPoof'): 'called from BodyEnemy.poof, inside the per-frame updates (#977)',
    ('entity/enemy/Spider.java', 'drawPoof'): 'called from BodyEnemy.poof, inside the per-frame updates (#977)',
    ('entity/enemy/Wolf.java', 'drawPoof'): 'called from BodyEnemy.poof, inside the per-frame updates (#977)',
    ('entity/enemy/Owl.java', 'drawPoof'): 'called from BodyEnemy.poof, inside the per-frame updates (#977)',
    ('entity/enemy/Magpie.java', 'drawPoof'): 'called from BodyEnemy.poof, inside the per-frame updates (#977)',
    ('entity/enemy/FlyingBeetle.java', 'drawPoof'): 'called from BodyEnemy.poof, inside the per-frame updates (#977)',
    ('entity/enemy/Owl.java', 'fadeClock'): 'called from BodyEnemy.bodyFade every frame the body is drawn (D101, #977)',
    ('entity/enemy/Magpie.java', 'fadeClock'): 'called from BodyEnemy.bodyFade every frame the body is drawn (D101, #977)',
    ('entity/enemy/Owl.java', 'settle'): 'called from RemainsEnemy.fall every frame the body falls (#977)',
    ('entity/enemy/Magpie.java', 'settle'): 'called from RemainsEnemy.fall every frame the body falls (#977)',
    ('entity/enemy/Wolf.java', 'settle'): 'called from RemainsEnemy.fall every frame the body falls (#977)',
    ('entity/enemy/FlyingBeetle.java', 'hears'): 'called from FlyingBeetle.patrol every frame',
    ('entity/enemy/FlyingBeetle.java', 'inBand'): 'called from FlyingBeetle.hears and lostHero every frame',
    ('entity/enemy/FlyingBeetle.java', 'lostHero'): 'called from FlyingBeetle.chase every frame',
    ('entity/enemy/FlyingBeetle.java', 'collidedWithActor'): 'called from Player, Fireball and Carryable updates every frame of contact',
    ('entity/enemy/FlyingBeetle.java', 'centreY'): 'called from the per-frame updates of FlyingBeetle',
    ('entity/enemy/FlyingBeetle.java', 'warningRemaining'): 'a public read of the wind-up, read by tests each frame; kept allocation-free for any per-frame caller',
    ('entity/enemy/FlyingBeetle.java', 'frameIndex'): 'called from FlyingBeetle.render every frame',
    ('entity/enemy/FlyingBeetle.java', 'drawnDrop'): 'called from FlyingBeetle.render every frame',
    ('entity/enemy/FlyingBeetle.java', 'clearSides'): 'called from FlyingBeetle.setDefeated, inside the per-frame updates',
    ('entity/enemy/FlyingBeetle.java', 'pushOff'): 'called from FlyingBeetle.clearSides for every solid',
    ('effects/BeetleFx.java', 'lineSpeck'): 'called from FlyingBeetle.windup 60 times a second (#330, D145)',
    ('effects/BeetleFx.java', 'gather'): 'called from FlyingBeetle.windup up to 150 times a second (D147)',
    ('effects/BeetleFx.java', 'domeBurst'): 'called from BeetleFx.burstAt, inside the per-frame updates (D147)',
    ('effects/BeetleFx.java', 'burstAt'): 'called from FlyingBeetle.burst, inside the per-frame updates',
    ('world/RoomGround.java', 'blocksObject'): 'called every frame by what flies, looks or throws: the fireball, the carried stone and torch, the sights and the projectiles of the monsters',
    ('world/RoomGround.java', 'overlapsBox'): 'called from RoomGround.blocksObject and spiderFloorAt for every solid',
    ('world/RoomGround.java', 'solidWithin'): 'called from the fairy guide every frame (#728)',
    ('world/RoomFx.java', 'inCameraView'): 'called from Wolf.gallop and startLeap and from TrapCues.heard and broke for a sound heard only on screen',
    ('world/RoomGround.java', 'surfaceUnder'): 'called from FlyingBeetle.tryCommit every frame of the chase, and from its burst and poof',
    ('world/RoomGround.java', 'floorInto'): 'called from RemainsEnemy.holdOn when a body lands or is pushed (#1055)',
    ('world/RoomGround.java', 'holdsAt'): 'called from RoomGround.floorInto for every block, lift and platform (#1055)',
    ('world/RoomGround.java', 'higherTop'): 'called from RoomGround.surfaceUnder for every solid',
    ('entity/enemy/Beetle.java', 'crawl'): 'called from Beetle.updateEnemy every frame (#327)',
    ('entity/enemy/Beetle.java', 'chase'): 'called from Beetle.updateEnemy every frame of the chase',
    ('entity/enemy/Beetle.java', 'windup'): 'called from Beetle.updateEnemy every frame of the wind-up',
    ('entity/enemy/Beetle.java', 'commit'): 'called from Beetle.chase when the hero touches the trigger box',
    ('entity/enemy/Beetle.java', 'burst'): 'called from Beetle.windup, Beetle.hitBySword and a stomp, inside the per-frame updates',
    ('entity/enemy/Beetle.java', 'reaches'): 'called from Beetle.burst inside the per-frame updates; the load check calls it too (D149)',
    ('entity/enemy/Beetle.java', 'blastBoundsInto'): 'the burst\'s bounds, read by route tests each frame; kept allocation-free for any per-frame caller',
    ('entity/enemy/Beetle.java', 'collidedWithActor'): 'called from Player, Fireball and Carryable updates every frame of contact',
    ('entity/enemy/Beetle.java', 'hears'): 'called from Beetle.crawl every frame',
    ('entity/enemy/Beetle.java', 'lostHero'): 'called from Beetle.chase every frame',
    ('entity/enemy/Beetle.java', 'touchesTrigger'): 'called from Beetle.chase every frame',
    ('entity/enemy/Beetle.java', 'frameIndex'): 'called from Beetle.render every frame',
    ('entity/Sway.java', 'update'): 'called from RemainsEnemy.lie and Decor.update every frame (D101, #1055; matched by name too)',
    ('effects/BeetleFx.java', 'speck'): 'called from Beetle.windup 50 to 150 times a second (#327)',
    ('effects/BeetleFx.java', 'burst'): 'called from Beetle.burst, inside the per-frame updates',
    ('effects/BeetleFx.java', 'poof'): 'called from Beetle.poof, inside the per-frame updates',
    ('effects/RemainsFx.java', 'crumble'): 'called from the crumble of every body, inside the per-frame updates (D101, #478)',
    ('effects/RemainsFx.java', 'burnGlow'): 'called from the burnUp of every body, inside the per-frame updates',
    ('effects/RemainsFx.java', 'burnFlame'): 'called from every burning body 70 times a second',
    ('effects/RemainsFx.java', 'burnOut'): 'called from every body at the end of its burn',
    ('entity/Sway.java', 'push'): 'called from RemainsEnemy.pushed and Decor.brush when an actor arrives at a body or a flower (D101, #1055)',
    ('entity/Sway.java', 'lift'): 'called from RemainsEnemy.drawSwung every frame a body is drawn (#1055)',
    ('entity/Sway.java', 'sink'): 'called from Sway.lift every frame a swaying body is drawn (#1055)',
    ('entity/Sway.java', 'moving'): 'called from Decor.playing (#1055)',
    ('entity/Sway.java', 'reset'): 'called from Sway.update when a swing has died away (#1055)',
    ('effects/SpiderFx.java', 'silk'): 'called from Spider.windup 60 times a second (#328)',
    ('effects/SpiderFx.java', 'line'): 'called from Spider.leap once per 2 px flown',
    ('effects/SpiderFx.java', 'bite'): 'called from Spider.leap when it lands',
    ('effects/SpiderFx.java', 'poof'): 'called from Spider.poof, inside the per-frame updates',
    ('entity/enemy/Spider.java', 'crawl'): 'called from Spider.updateEnemy every frame (#328)',
    ('entity/enemy/Spider.java', 'chase'): 'called from Spider.updateEnemy every frame of the chase',
    ('entity/enemy/Spider.java', 'inPounceBox'): 'called from Spider.chase every frame',
    ('entity/enemy/Spider.java', 'commit'): 'called from Spider.chase when the hero touches the pounce box',
    ('entity/enemy/Spider.java', 'reachableLanding'): 'called from Spider.commit every frame the hero stays in the pounce box while it cannot bite him (#497)',
    ('entity/enemy/Spider.java', 'floorAt'): 'called from Spider.reachableLanding, in a loop, from commit (#497)',
    ('entity/enemy/Spider.java', 'solidAt'): 'called from Spider.reachableLanding, in a loop, from commit (#497)',
    ('world/RoomGround.java', 'spiderFloorAt'): 'called from Spider.floorAt, in a loop, from commit (#497)',
    ('world/RoomGround.java', 'isLadderTop'): 'called from RoomGround.spiderFloorAt (#497)',
    ('entity/enemy/Spider.java', 'windup'): 'called from Spider.updateEnemy every frame of the wind-up',
    ('entity/enemy/Spider.java', 'leap'): 'called from Spider.updateEnemy every frame of the leap',
    ('entity/enemy/Spider.java', 'bite'): 'called from Spider.updateEnemy every frame of the bite',
    ('entity/enemy/Spider.java', 'recover'): 'called from Spider.updateEnemy every frame of the recovery',
    ('entity/enemy/Spider.java', 'checkBite'): 'called from Spider.leap and Spider.bite every frame',
    ('entity/enemy/Spider.java', 'hears'): 'called from Spider.crawl every frame',
    ('entity/enemy/Spider.java', 'lostHero'): 'called from Spider.chase every frame',
    ('entity/enemy/Spider.java', 'frameIndex'): 'called from Spider.render every frame',
    ('entity/enemy/Spider.java', 'fangBoxInto'): 'called from Spider.checkBite every frame of the leap and the bite',
    ('entity/enemy/Spider.java', 'pounceBoxInto'): 'called from Spider.inPounceBox every frame of the chase',
    ('entity/enemy/Spider.java', 'fangX'): 'called from Spider.windup, leap, land and checkBite every frame of the pounce',
    ('entity/enemy/Spider.java', 'warningRemaining'): 'a public read of the wind-up, read by tests each frame; kept allocation-free for any per-frame caller',
    ('entity/enemy/Spider.java', 'leapBodyInto'): 'called from Spider.leap every frame of the leap',
    ('entity/enemy/Spider.java', 'land'): 'called from Spider.leap when it lands or meets a solid',
    ('entity/enemy/Spider.java', 'travel'): 'called from Spider.crawl and Spider.chase every frame it moves along its route (#483, D103)',
    ('entity/enemy/Spider.java', 'aim'): 'called from Spider.chase every frame: the route point nearest the hero',
    ('entity/enemy/Spider.java', 'climbTo'): 'called from Spider.chase every frame it chases on a wall',
    ('entity/enemy/Spider.java', 'heroDropSide'): 'called from Spider.chase every frame',
    ('entity/enemy/Spider.java', 'atLip'): 'called from Spider.chase every frame the hero is in a drop box',
    ('entity/enemy/Spider.java', 'setUp'): 'called from Spider.chase when the drop winds up',
    ('entity/enemy/Spider.java', 'set'): 'called from Spider.updateEnemy every frame of the drop wind-up',
    ('entity/enemy/Spider.java', 'drop'): 'called from Spider.updateEnemy every frame of the drop',
    ('entity/enemy/Spider.java', 'dangle'): 'called from Spider.updateEnemy every frame of the bite at the thread end',
    ('entity/enemy/Spider.java', 'hang'): 'called from Spider.updateEnemy every frame it hangs',
    ('entity/enemy/Spider.java', 'reel'): 'called from Spider.updateEnemy every frame it reels up',
    ('entity/enemy/Spider.java', 'checkDropBite'): 'called from Spider.drop and Spider.dangle every frame',
    ('entity/enemy/Spider.java', 'hangFangsInto'): 'called from Spider.checkDropBite and fangBoxInto every frame of the drop',
    ('entity/enemy/Spider.java', 'isThreadPose'): 'called from Spider.updateEnemy, boundsInto and render every frame',
    ('entity/enemy/Spider.java', 'isWallPose'): 'called from Spider.updateEnemy, boundsInto and render every frame',
    ('entity/enemy/Spider.java', 'boundsInto'): 'the body box by pose, called by every combat and physics read of the spider every frame',
    ('entity/enemy/Spider.java', 'duSign'): 'called from Spider.travel, atEnd and crawl every frame',
    ('entity/enemy/Spider.java', 'coordinate'): 'called from Spider.atEnd every frame',
    ('entity/enemy/Spider.java', 'atEnd'): 'called from Spider.crawl, atLip and updateEnemy every frame',
    ('entity/enemy/Spider.java', 'hasNext'): 'called from Spider.crawl, travel and updateEnemy every frame',
    ('entity/enemy/Spider.java', 'enterLeg'): 'called from Spider.travel and updateEnemy when it rounds a corner, and from reel',
    ('entity/enemy/Spider.java', 'heroDistanceSquared'): 'called from Spider.hears and lostHero every frame',
    ('entity/enemy/Spider.java', 'centreY'): 'called from Spider.turnToHero',
    ('entity/enemy/Spider.java', 'snap'): 'called from Spider.setDefeated when it is killed on its thread',
    ('entity/enemy/Spider.java', 'bob'): 'called from Spider.render every frame it hangs',
    ('entity/enemy/Spider.java', 'dropBoxInto'): 'called from Spider.heroDropSide every frame (Route.dropBoxInto)',
    ('effects/SpiderFx.java', 'silkDown'): 'called from Spider.set 60 times a second (#483, D103)',
    ('effects/SpiderFx.java', 'shed'): 'called from Spider.drop once per 6 px of thread paid out',
    ('effects/SpiderFx.java', 'snap'): 'called from Spider.snap when a spider is killed on its thread',
    ('entity/enemy/Beetle.java', 'warningRemaining'): 'a public read of the wind-up, read by tests each frame; kept allocation-free for any per-frame caller',
    ('entity/enemy/Beetle.java', 'triggerBoxInto'): 'called from Beetle.touchesTrigger every frame of the chase',
    ('entity/enemy/Snail.java', 'crawl'): 'called from Snail.updateEnemy every frame (#329, D106)',
    ('entity/enemy/Snail.java', 'pause'): 'called from Snail.updateEnemy every frame of the pause at a range end',
    ('entity/enemy/Snail.java', 'startNotice'): 'called from Snail.crawl and Snail.pause when it sees the hero',
    ('entity/enemy/Snail.java', 'watch'): 'called from Snail.updateEnemy every frame it watches the hero',
    ('entity/enemy/Snail.java', 'reload'): 'called from Snail.updateEnemy every frame of the reload',
    ('entity/enemy/Snail.java', 'track'): 'called from Snail.watch, reload and the spit every frame',
    ('entity/enemy/Snail.java', 'lose'): 'called from Snail.track when it loses the hero',
    ('entity/enemy/Snail.java', 'commit'): 'called from Snail.watch when the hero is in its line',
    ('entity/enemy/Snail.java', 'windup'): 'called from Snail.updateEnemy every frame of the wind-up',
    ('entity/enemy/Snail.java', 'spit'): 'called from Snail.windup when the warning ends',
    ('entity/enemy/Snail.java', 'lineEnd'): 'called from Snail.windup and lineInto every frame (a trace of fixed steps over RoomGround.blocksObject)',
    ('entity/enemy/BodyEnemy.java', 'lineEnd'): 'called from the snail and the frog every frame (a trace of fixed steps over RoomGround.blocksObject)',
    ('entity/enemy/Snail.java', 'seesTowards'): 'called from Snail.sees and seesBehind every frame',
    ('entity/enemy/Snail.java', 'sees'): 'called from Snail.crawl, pause and track every frame',
    ('entity/enemy/Snail.java', 'seesBehind'): 'called from Snail.track every frame',
    ('entity/enemy/Snail.java', 'lineInto'): 'called from Snail.heroInLine every frame it watches',
    ('entity/enemy/Snail.java', 'heroInLine'): 'called from Snail.watch every frame',
    ('entity/enemy/Snail.java', 'endGob'): 'called from Snail.updateGob when the gob ends',
    ('entity/enemy/Snail.java', 'isBreakable'): 'called from the Player, Fireball and Carryable weapon loops every frame (D106)',
    ('entity/enemy/Snail.java', 'breakableInto'): 'called from the Player, Fireball and Carryable weapon loops every frame a gob flies',
    ('entity/enemy/Snail.java', 'breakApart'): 'called from the Player, Fireball and Carryable weapon loops when a weapon reaches the gob',
    ('entity/enemy/Snail.java', 'mouthX'): 'called from Snail.windup, spit and lineEnd every frame',
    ('entity/enemy/Snail.java', 'lineY'): 'called from Snail.windup, spit and lineEnd every frame',
    ('entity/enemy/Snail.java', 'frameIndex'): 'called from Snail.render every frame',
    ('entity/enemy/Snail.java', 'finish'): 'called from Snail.fall, burn and crumble',
    ('effects/SnailFx.java', 'speck'): 'called from Snail.windup 40 times a second (#329)',
    ('effects/SnailFx.java', 'swell'): 'called from Snail.windup 30 times a second',
    ('effects/SnailFx.java', 'drip'): 'called from Snail.updateGob once per 12 px flown',
    ('effects/SnailFx.java', 'splat'): 'called from Snail.updateGob, breakApart and setDefeated when a gob ends',
    ('effects/SnailFx.java', 'steam'): 'called from Snail.breakApart when fire takes the gob',
    ('effects/SnailFx.java', 'poof'): 'called from Snail.poof, inside the per-frame updates',
    ('entity/enemy/Magpie.java', 'play'): 'called from Magpie.updateEnemy every frame it perches (#949, D221)',
    ('entity/enemy/Magpie.java', 'startNotice'): 'called from Magpie.play and track when it sees the hero',
    ('entity/enemy/Magpie.java', 'aim'): 'called from Magpie.updateEnemy every frame it aims',
    ('entity/enemy/Magpie.java', 'reload'): 'called from Magpie.updateEnemy every frame of the reload',
    ('entity/enemy/Magpie.java', 'track'): 'called from Magpie.aim and reload every frame',
    ('entity/enemy/Magpie.java', 'lose'): 'called from Magpie.track when it loses the hero',
    ('entity/enemy/Magpie.java', 'commit'): 'called from Magpie.aim when the hero runs',
    ('entity/enemy/Magpie.java', 'windup'): 'called from Magpie.updateEnemy every frame of the wind-up',
    ('entity/enemy/Magpie.java', 'throwCone'): 'called from Magpie.windup when the warning ends',
    ('entity/enemy/Magpie.java', 'sees'): 'called from Magpie.play and track every frame (a ray over RoomGround.blocksObject)',
    ('entity/objects/AimedThrow.java', 'aim'): 'called from the magpie and the dripping stalactite when they fix a spot (a search of fixed steps)',
    ('entity/objects/AimedThrow.java', 'surfaceAt'): 'called from AimedThrow.aim (fixed-step column searches over RoomGround.surfaceUnder and blocksObject)',
    ('entity/objects/AimedThrow.java', 'update'): 'called every frame by the magpie and the dripping stalactite that own the throw',
    ('entity/objects/AimedThrow.java', 'stoppedBySolid'): 'called from AimedThrow.update every substep of a flying thing (a march of fixed steps)',
    ('entity/objects/AimedThrow.java', 'land'): 'called from AimedThrow.update when the thing lands',
    ('entity/objects/AimedThrow.java', 'heroInBurst'): 'called from AimedThrow.update every frame of the burst',
    ('entity/objects/AimedThrow.java', 'end'): 'called from AimedThrow.update when the thing ends on the hero or a solid',
    ('entity/objects/AimedThrow.java', 'breakApart'): 'called from the weapon loops through the owner when a weapon reaches the thing',
    ('entity/objects/AimedThrow.java', 'renderShadow'): 'called every frame the shadow shows',
    ('entity/objects/AimedThrow.java', 'floorStrip'): 'called every frame the shadow or the stain shows',
    ('entity/objects/DripStalactite.java', 'release'): 'called from DripStalactite.update when the warning ends',
    ('entity/objects/DripStalactite.java', 'sees'): 'called from DripStalactite.update every frame it is ready',
    ('entity/objects/DripStalactite.java', 'path'): 'called from AimedThrow.update every substep of a flying drop',
    ('entity/objects/DripStalactite.java', 'burst'): 'called from AimedThrow when a drop ends',
    ('entity/objects/DripStalactite.java', 'frame'): 'called from DripStalactite.render every frame',
    ('entity/enemy/Magpie.java', 'conePath'): 'called from Magpie.path and the tests, every substep',
    ('entity/enemy/Magpie.java', 'finish'): 'called from Magpie.fall, burn and crumble',
    ('entity/enemy/Magpie.java', 'heroMoving'): 'called from Magpie.aim and commit every frame',
    ('entity/enemy/Magpie.java', 'playFrame'): 'called from Magpie.render every frame',
    ('entity/enemy/Magpie.java', 'playConeUp'): 'called from Magpie.render every frame',
    ('entity/enemy/Magpie.java', 'renderPlayCone'): 'called from Magpie.render every frame',
    ('effects/MagpieFx.java', 'spark'): 'called from Magpie.windup and flew while a cone flies',
    ('effects/MagpieFx.java', 'burst'): 'called from Magpie.burst when the cone lands',
    ('effects/MagpieFx.java', 'cut'): 'called from Magpie.broken when a blade or a stone breaks the cone',
    ('effects/MagpieFx.java', 'steam'): 'called from Magpie.broken when fire takes the cone',
    ('effects/MagpieFx.java', 'poof'): 'called from Magpie.poof, inside the per-frame updates',
    ('entity/enemy/Owl.java', 'perch'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/Owl.java', 'tickClock'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/Owl.java', 'observe'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/Owl.java', 'heroCentreX'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/Owl.java', 'inRange'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/Owl.java', 'sees'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/Owl.java', 'startDive'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/Owl.java', 'aim'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/Owl.java', 'dive'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/Owl.java', 'beginReturn'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/Owl.java', 'fly'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/Owl.java', 'collidedWithActor'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/RemainsEnemy.java', 'hitBySword'): 'called from the weapon loops of Player when a swing reaches a monster (D101, #977)',
    ('entity/enemy/RemainsEnemy.java', 'strike'): 'called from RemainsEnemy.hitBySword when a swing reaches a living monster (#977)',
    ('entity/enemy/Hedgehog.java', 'strike'): 'called from RemainsEnemy.hitBySword when a swing reaches a living hedgehog (#977)',
    ('entity/enemy/Beetle.java', 'strike'): 'called from RemainsEnemy.hitBySword when a swing reaches a living beetle (#977)',
    ('entity/enemy/FlyingBeetle.java', 'strike'): 'called from RemainsEnemy.hitBySword when a swing reaches a living flying beetle (#977)',
    ('entity/enemy/Owl.java', 'frameIndex'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/Owl.java', 'bob'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/Owl.java', 'centreY'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/Owl.java', 'eyeX'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/Owl.java', 'eyeY'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('entity/enemy/Owl.java', 'strikePending'): 'called from Owl.update, updateEnemy or render every frame, or from the weapon loops (#955, D250)',
    ('effects/OwlFx.java', 'shed'): 'called from Owl.dive, setDefeated and poof, inside the per-frame updates (#955, D250)',
    ('effects/OwlFx.java', 'launch'): 'called from Owl.dive, setDefeated and poof, inside the per-frame updates (#955, D250)',
    ('effects/OwlFx.java', 'poof'): 'called from Owl.dive, setDefeated and poof, inside the per-frame updates (#955, D250)',
    ('entity/objects/BrambleChase.java', 'come'): 'called from BrambleChase.update every frame (#957, D252)',
    ('entity/objects/BrambleChase.java', 'shed'): 'called from BrambleChase.update every frame (#957, D252)',
    ('entity/objects/BrambleChase.java', 'creepStep'): 'called from BrambleChase.update every frame (#957, D252)',
    ('entity/objects/BrambleChase.java', 'lashReach'): 'called from BrambleChase.lethalTo and renderWall every frame (#957, D252)',
    ('entity/objects/BrambleChase.java', 'lashTop'): 'called from BrambleChase.lethalTo and renderWall every frame (#957, D252)',
    ('entity/objects/BrambleChase.java', 'lashes'): 'called from BrambleChase.lethalTo and renderWall every frame (#957, D252)',
    ('entity/objects/BrambleChase.java', 'swaySpeed'): 'called from BrambleChase.renderWall every frame (#957, D252)',
    ('entity/objects/BrambleChase.java', 'caught'): 'called from Level.killOnLethalHazards, a per-frame loop (#957, D252)',
    ('entity/enemy/Wolf.java', 'trot'): 'called every frame it patrols (#331, D115)',
    ('entity/enemy/Wolf.java', 'sniff'): 'called every frame of the sniff at a range end (#331, D115)',
    ('entity/enemy/Wolf.java', 'notices'): 'called from Wolf.trot and Wolf.sniff every frame (#331, D115)',
    ('entity/enemy/Wolf.java', 'startNotice'): 'called from Wolf.trot and Wolf.sniff when it notices the hero (#331, D115)',
    ('entity/enemy/Wolf.java', 'chase'): 'called every frame of the chase (#331, D115)',
    ('entity/enemy/Wolf.java', 'arrive'): 'called from Wolf.chase when it reaches its target (#331, D115)',
    ('entity/enemy/Wolf.java', 'bay'): 'called every frame it bays (#331, D115)',
    ('entity/enemy/Wolf.java', 'targetX'): 'called from Wolf.chase and bay every frame (#331, D115)',
    ('entity/enemy/Wolf.java', 'senses'): 'called from Wolf.chase and bay every frame (#331, D115)',
    ('entity/enemy/Wolf.java', 'skid'): 'called every frame of a skid (#331, D115)',
    ('entity/enemy/Wolf.java', 'gallop'): 'called from Wolf.chase every frame it runs (#331, D115)',
    ('entity/enemy/Wolf.java', 'bodyBoundsInto'): 'called from Wolf.gallop (#331, D115)',
    ('entity/enemy/Wolf.java', 'giveUp'): 'called from Wolf.chase, bay and recover (#331, D115)',
    ('entity/enemy/Wolf.java', 'hears'): 'called from Wolf.notices and senses every frame (#331, D115)',
    ('entity/enemy/Wolf.java', 'sees'): 'called from Wolf.notices and senses every frame (a trace of fixed steps over RoomGround.blocksObject) (#331, D115)',
    ('entity/enemy/Wolf.java', 'sightEnd'): 'called from Wolf.sees every frame (#331, D115)',
    ('entity/enemy/Wolf.java', 'inCommitBox'): 'called from Wolf.chase, arrive and bay every frame (#331, D115)',
    ('entity/enemy/Wolf.java', 'commit'): 'called from Wolf.chase, arrive and bay when the hero touches the lunge box (#331, D115)',
    ('entity/enemy/Wolf.java', 'reachableEnd'): 'called from Wolf.commit (fixed 2 px steps over RoomGround.spiderFloorAt and blocksObject) (#331, D115)',
    ('entity/enemy/Wolf.java', 'floorAt'): 'called from Wolf.reachableEnd (#331, D115)',
    ('entity/enemy/Wolf.java', 'solidAt'): 'called from Wolf.reachableEnd, lunge and beforeFall (#331, D115)',
    ('entity/enemy/Wolf.java', 'windup'): 'called every frame of the wind-up (#331, D115)',
    ('entity/enemy/Wolf.java', 'lunge'): 'called every frame of the lunge (#331, D115)',
    ('entity/enemy/Wolf.java', 'land'): 'called from Wolf.lunge when the line ends (#331, D115)',
    ('entity/enemy/Wolf.java', 'bite'): 'called every frame of the bite (#331, D115)',
    ('entity/enemy/Wolf.java', 'recover'): 'called every frame of the recovery (#331, D115)',
    ('entity/enemy/Wolf.java', 'checkBite'): 'called from Wolf.lunge, land and bite every frame (#331, D115)',
    ('entity/enemy/Wolf.java', 'collidedWithActor'): 'called from Player, Fireball and Carryable updates every frame of contact (#331, D115)',
    ('entity/enemy/Wolf.java', 'beforeFall'): 'called from BodyEnemy.updateBody every frame of the body (#331, D115)',
    ('entity/enemy/Wolf.java', 'frameIndex'): 'called from Wolf.render every frame (#331, D115)',
    ('entity/enemy/Wolf.java', 'jawBoxInto'): 'called from Wolf.checkBite and commitBoxInto every frame (#331, D115)',
    ('entity/enemy/Wolf.java', 'commitBoxInto'): 'called from Wolf.inCommitBox every frame (#331, D115)',
    ('entity/enemy/Wolf.java', 'jawFrontX'): 'called from Wolf.sees, windup, lunge and checkBite every frame (#331, D115)',
    ('entity/enemy/Wolf.java', 'centreX'): 'called from Wolf.chase, poof and the gallop sound (#331, D115)',
    ('entity/enemy/Wolf.java', 'floorY'): 'called from Wolf.sees and the effects every frame (#331, D115)',
    ('effects/WolfFx.java', 'breath'): 'called from Wolf.windup 60 times a second (#331, D115)',
    ('effects/WolfFx.java', 'skid'): 'called from Wolf.skid every 0.04 s and Wolf.commit',
    ('effects/WolfFx.java', 'bite'): 'called from Wolf.land, inside the per-frame updates',
    ('effects/WolfFx.java', 'poof'): 'called from Wolf.poof, inside the per-frame updates',
    ('effects/FireballFx.java', 'trail'): 'called from Fireball.update once per 2 px flown (#397)',
    ('effects/FireballFx.java', 'hit'): 'called from Fireball.update when the ball stops on terrain, a monster, a stump or root or a hive',
    ('effects/FireballFx.java', 'heavyHit'): 'called from Fireball.update when the ball stops on the boss',
    ('effects/FireballFx.java', 'fizzle'): 'called from Fireball.update when the ball burns out or the hero can no longer fight (#503)',
    ('effects/FireballFx.java', 'halo'): 'called from FireballFx.hit, heavyHit and fizzle, inside Fireball.update',
    ('effects/FireballFx.java', 'flame'): 'called from every FireballFx spawn helper, inside Fireball.update',
    ('effects/RingPool.java', 'start'): 'called from FireballFx.hit and heavyHit, inside Fireball.update, from PickupSparksFx.burst and from SporeCloud.burst (writes a fixed ring slot)',
    ('effects/FireballFx.java', 'sparkCone'): 'called from FireballFx.hit and heavyHit, inside Fireball.update',
    ('effects/FireballFx.java', 'drawBallHalo'): 'called from Fireball.render every frame a ball flies',
    ('entity/items/Fireball.java', 'fizzle'): 'called from Fireball.update when the ball stops on terrain, burns out or the hero can no longer fight (#503)',
    ('world/Level.java', 'stepNewThrows'): 'called from Level.update every frame: flies a stone or torch thrown this frame its first step (#505); an index loop over objects, no iterator',
    ('entity/items/Carryable.java', 'stepIfJustThrown'): 'called from Level.stepNewThrows for every Carryable every frame (#505); a flag test, then Carryable.fly (the flight alone)',
    ('world/Level.java', 'stepNewFireballs'): 'called from Level.update every frame: flies a ball cast this frame its first step (#503); an index loop over pendingSpawns, no iterator',
    ('entity/items/Fireball.java', 'burst'): 'called from Fireball.update when the ball stops',
    ('effects/SporeCloud.java', 'burst'): 'called from FungusTrap.update when the swell ends (writes the cloud into the fixed pool)',
    ('effects/SporeCloud.java', 'sparks'): 'called from SporeCloud.burst, inside FungusTrap.update',
    ('entity/objects/HoneyFungus.java', 'burst'): 'called from FungusTrap.update when the swell ends (writes the spores into the fixed pool)',
    ('ui/FairyGuide.java', 'offscreenTarget'): 'called from FairyGuide.update every frame (D87: picks the off-screen mechanism)',
    ('ui/FairyGuide.java', 'nearestOffscreen'): 'called from FairyGuide.offscreenTarget every frame',
    ('ui/FairyGuide.java', 'sizeCue'): 'called from FairyGuide.update on the first frame after a pull (D87 update (#434))',
    ('ui/FairyGuide.java', 'setKey'): 'called from FairyGuide.offscreenTarget every frame (D87 update (#434))',
    ('ui/FairyGuide.java', 'angle'): 'called from FairyGuide.offscreenTarget and scanKeys (D87 update (#434))',
    ('ui/FairyGuide.java', 'keyLess'): 'called from FairyGuide.scanKeys (D87 update (#434))',
    ('ui/FairyGuide.java', 'nextAfterKey'): 'called from FairyGuide.offscreenTarget at each hop (D87 update (#434))',
    ('ui/FairyGuide.java', 'scanKeys'): 'called from FairyGuide.nextAfterKey (D87 update (#434))',
    ('ui/FairyGuide.java', 'edgePoint'): 'called from FairyGuide.update every frame an off-screen mechanism is marked',
    ('entity/player/Player.java', 'collectLinkedTargets'): 'called from FairyGuide.update every frame (D87)',
    ('entity/player/Player.java', 'selectedInteraction'): 'called every frame a target is selected, by the fairy guide and the hint text (D87: now a reused instance)',
    ('ui/Overlay.java', 'title'): 'called from KimeriaGame.renderOverlay every menu frame (#464)',
    ('ui/Overlay.java', 'body'): 'called from KimeriaGame.renderOverlay every frame of a screen with body text (#464)',
    ('ui/Overlay.java', 'hint'): 'called from KimeriaGame.renderOverlay every menu frame (#464)',
    ('ui/Overlay.java', 'topRight'): 'called from KimeriaGame.render every frame of the debug FPS counter (#464)',
    ('ui/Overlay.java', 'wrapped'): 'called from Overlay.body and hint every menu frame (#464)',
    ('ui/Overlay.java', 'line'): 'called from Overlay.title every menu frame (#464)',
    ('KimeriaGame.java', 'pageParagraph'): 'called from drawBookMenu every frame of the About page (#903)',
    ('ui/Overlay.java', 'pageRows'): 'called from KimeriaGame.drawBookMenu every frame of a page of the book (#903)',
    ('ui/Overlay.java', 'newMark'): 'called from Overlay.drawRows every frame of a page with an unread row (#1224)',
    ('ui/Overlay.java', 'newMarkRight'): 'called from Overlay.drawRows every frame of a page with an unread row (#1224)',
    ('ui/Overlay.java', 'clip'): 'called from KimeriaGame.renderOverlay while the pause page is uncovered, and for a turning leaf (#1224)',
    ('ui/Overlay.java', 'endClip'): 'called from KimeriaGame.renderOverlay while the pause page is uncovered, and for a turning leaf (#1224)',
    ('ui/PauseBook.java', 'place'): 'called from PauseBook.draw every paused frame (#1224)',
    ('ui/PauseBook.java', 'right'): 'called from KimeriaGame.renderOverlay every frame the pause drawing moves (#1224)',
    ('ui/PauseBook.java', 'progress'): 'called from PauseBook.draw every paused frame (#1224)',
    ('KimeriaGame.java', 'markHero'): 'called from KimeriaGame.renderPausePage every paused frame (#1224)',
    ('KimeriaGame.java', 'roomLabelText'): 'called from KimeriaGame.renderOverlay every frame of play and of a pause (#869)',
    ('KimeriaGame.java', 'beginBuffer'): 'called for every offscreen pass of a frame (#1224)',
    ('KimeriaGame.java', 'endBuffer'): 'called for every offscreen pass of a frame (#1224)',
    ('KimeriaGame.java', 'pageTurning'): 'called from KimeriaGame.render and renderOverlay every menu frame (#903)',
    ('ui/Overlay.java', 'pageText'): 'called for the words of a page of the book, every frame (#903)',
    ('ui/Overlay.java', 'pageHeading'): 'called for a heading of the book, every frame (#903)',
    ('ui/Overlay.java', 'pointerMoved'): 'called from Overlay.pageRows every menu frame (#903)',
    ('ui/Overlay.java', 'startOnCover'): 'called from KimeriaGame.renderOverlay every frame of the web start screen (#903)',
    ('ui/Overlay.java', 'queueText'): 'called for every queued text, every menu frame',
    ('ui/Overlay.java', 'clearText'): 'called from Overlay.beginFrame and flushText every frame',
    ('ui/Overlay.java', 'beginFrame'): 'called from KimeriaGame.render every frame',
    ('ui/Overlay.java', 'flushText'): 'called from KimeriaGame.render every frame',
    ('ui/Menu.java', 'visibleCount'): 'called from Menu.moveSelection, a press at a time, on the menu frame',
    ('ui/Menu.java', 'ensureVisibleSelection'): 'called from Overlay.pageRows every menu frame',
    ('ui/ValueLabel.java', 'get'): 'read every frame wherever a "Label: value" item is drawn as one string (#464); the book draws name and value apart',
    ('KimeriaGame.java', 'mouseLogical'): 'called from renderOverlay and updateHealer every frame',
}
# (file, method, kind) -> what the excluded code carries and why fixing it would lose that.
# Existing hot-path allocations are NOT listed: the check only looks at changed lines, so touching one means fixing it.
ALLOWED = {
    ('world/Level.java', 'renderDebug', 'iterator'):
        'F1 collider/hitbox gizmos, drawn only while the debug flag is on: a measurement overlay, not a gameplay frame',
    ('ui/Overlay.java', 'wrapped', 'new'):
        'the kept layout itself, built the first time a string is shown or when its width or colour changes (AllocationBudgetTest.menuFrame)',
    ('ui/Overlay.java', 'line', 'new'):
        'the kept layout itself, built the first time a string is shown (AllocationBudgetTest.menuFrame)',
    ('ui/ValueLabel.java', 'get', 'string'):
        'the label itself, joined only when the language or the value changes (a menu event); an unchanged frame returns the kept string (AllocationBudgetTest.menuFrame)',
}

RULES = {
    'new': re.compile(r'\bnew\s+(?P<type>[\w.]+)(?:\s*<[^;()]*?>)?\s*[(\[]'),
    'string': re.compile(r'\bString\s*\.\s*(?:format|valueOf)\s*\(|"[ ]*"\s*\+|\+(?!=)\s*"[ ]*"|\+=\s*"[ ]*"'),
    'factory': re.compile(r'\.\s*stream\s*\(\s*\)|\b(?:List|Set|Map)\s*\.\s*of\s*\(|\bArrays\s*\.\s*asList\s*\(|\bCollections\s*\.\s*\w+\s*\('),
    'iterator': None,  # needs the file's declarations, see iterator_hits
    'lambda': None,    # needs the surrounding statement, see lambda_hits
}
ADVICE = {
    'new': 'no `new` per frame: reuse a field or a fixed array, pool with DefaultPool/PoolManager, or cache it',
    'string': 'String.format/valueOf/concatenation allocates: cache the text or change it only when its inputs change',
    'factory': 'this factory/stream call allocates: use a reused libGDX Array/FloatArray and an index loop',
    'iterator': 'for-each over a List/Set/Map creates an Iterator: use an index loop or a libGDX Array',
    'lambda': 'lambda in a hot method (it allocates when it captures): use a field or a named method reference cached once',
}
EXCEPTION_TYPE = re.compile(r'(?:Exception|Error|Throwable)$')
COLLECTION_TYPES = ('List|ArrayList|LinkedList|Set|HashSet|LinkedHashSet|TreeSet|SortedSet|Collection|Map|HashMap|'
                    'LinkedHashMap|TreeMap|Iterable|Queue|Deque|ArrayDeque')
DECLARATION = re.compile(r'\b(?:' + COLLECTION_TYPES + r')\s*<[^;=(){}]*>\s+(\w+)\s*[;=,)]')
FOR_EACH = re.compile(r'\bfor\s*\([^;()]*?:\s*(?:this\s*\.\s*)?(\w+)\s*(?P<call>\.\s*(?:values|keySet|entrySet)\s*\(\s*\))?\s*\)')
NON_CODE = re.compile(r'//[^\n]*|/\*[\s\S]*?\*/|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'')
METHOD = re.compile(
    r'(?:^|[;{}])\s*(?:@\w+(?:\([^)]*\))?\s*)*(?:(?:public|private|protected|static|final|synchronized|abstract|default)\s+)*'
    r'(?:<[^>]+>\s+)?(?:[\w<>?\[\],.]+\s+)?(\w+)\s*\([^;{}]*\)\s*(?:throws\s+[\w.,\s]+)?\{')
NOT_METHODS = {'if', 'for', 'while', 'switch', 'catch', 'synchronized', 'return', 'new', 'else', 'try', 'do'}


def code_only(text):
    """Blank comments and literals but keep the quotes of a string, so concatenation stays visible."""
    def blank(match):
        literal = match[0]
        if literal.startswith('"'):
            return '"' + ''.join('\n' if c == '\n' else ' ' for c in literal[1:-1]) + '"'
        return ''.join('\n' if c == '\n' else ' ' for c in literal)
    return NON_CODE.sub(blank, text)


def methods(code):
    found = []
    for match in METHOD.finditer(code):
        name = match[1]
        if name in NOT_METHODS:
            continue
        start = match.end() - 1
        depth = 1
        end = start + 1
        while end < len(code) and depth:
            depth += (code[end] == '{') - (code[end] == '}')
            end += 1
        found.append((start, end, name))
    return found


def owner_of(spans, position):
    inside = [(b - a, name) for a, b, name in spans if a <= position < b]
    return min(inside)[1] if inside else None


def is_hot(path, name):
    return name is not None and (HOT_NAME.match(name) or (path, name) in HOT_METHODS)


def lambda_hits(code):
    for match in re.finditer(r'->', code):
        segment = code[max(code.rfind(';', 0, match.start()), code.rfind('{', 0, match.start()), code.rfind('}', 0, match.start())) + 1:match.start()]
        # `case X ->` and `default ->` are switch arms, not lambdas.
        if re.match(r'\s*(?:case\b|default\b)', segment) and '->' not in segment:
            continue
        yield match.start()


def iterator_hits(code):
    names = set(DECLARATION.findall(code))
    for match in FOR_EACH.finditer(code):
        if match[1] in names:
            yield match.start()


def hits(path, source):
    """Every (line, method, kind, text) in a hot method, allowed or not."""
    code = code_only(source)
    spans = methods(code)
    found = []

    def add(position, kind):
        owner = owner_of(spans, position)
        if is_hot(path, owner):
            line = code.count('\n', 0, position) + 1
            found.append((line, owner, kind, source.splitlines()[line - 1].strip()))

    for kind, pattern in RULES.items():
        if pattern is not None:
            for match in pattern.finditer(code):
                if kind == 'new' and EXCEPTION_TYPE.search(match['type']):
                    continue
                add(match.start(), kind)
    for position in iterator_hits(code):
        add(position, 'iterator')
    for position in lambda_hits(code):
        add(position, 'lambda')
    return sorted(set(found))


def violations(path, source, added=None):
    """Hits on changed lines (all lines when `added` is None) that no ALLOWED entry covers."""
    issues = []
    for line, owner, kind, _ in hits(path, source):
        if added is not None and line not in added:
            continue
        if (path, owner, kind) in ALLOWED:
            continue
        issues.append(f'{path}:{line} ({owner}): {ADVICE[kind]}')
    return issues


def git(root, *args):
    return subprocess.check_output(['git', '-C', str(root), *args], text=True, encoding='utf-8', stderr=subprocess.PIPE)


def changed_lines(root, base):
    if base == git_base.AUTO:
        base = git_base.resolve(root, base, 'Allocation check')
    if base == 'HEAD':
        try:
            git(root, 'rev-parse', '--verify', 'HEAD')
        except subprocess.CalledProcessError:
            # A new repository has no legacy code: both staged and untracked files are new.
            return {path: None for path in git(root, 'ls-files', '--cached', '--others',
                '--exclude-standard', '--', *SOURCE_PATHS).splitlines()}
    else:
        base = git(root, 'merge-base', 'HEAD', base).strip()
    patch = git(root, 'diff', '--no-ext-diff', '--no-color', '--unified=0', base, '--', *SOURCE_PATHS)
    result = {}
    path = None
    line = 0
    for text in patch.splitlines():
        if text.startswith('+++ b/'):
            path = text[6:]
        elif text.startswith('@@'):
            line = int(re.search(r'\+(\d+)', text)[1])
        elif text.startswith('+') and path:
            result.setdefault(path, set()).add(line)
            line += 1
        elif text.startswith(' '):
            line += 1
    for path in git(root, 'ls-files', '--others', '--exclude-standard', '--', *SOURCE_PATHS).splitlines():
        result[path] = None
    return result


def relative(path):
    return path[len(BASE):] if path.startswith(BASE) else path


def check(root, base='HEAD'):
    issues = []
    for path, added in sorted(changed_lines(root, base).items()):
        file = root / path
        if path.endswith('.java') and file.is_file():
            issues.extend(violations(relative(path), file.read_text(encoding='utf-8'), added))
    return issues


def all_hits(root):
    directory = root / BASE
    if not directory.is_dir():
        raise ValueError(f'Java source directory is missing: {directory}')
    lines = []
    for file in sorted(directory.rglob('*.java')):
        path = file.relative_to(directory).as_posix()
        for line, owner, kind, text in hits(path, file.read_text(encoding='utf-8')):
            allowed = ALLOWED.get((path, owner, kind))
            note = f'  [allowed: {allowed}]' if allowed else ''
            lines.append(f'{path}:{line} ({owner}) {kind}: {text}{note}')
    return lines


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--root', type=Path, default=ROOT)
    parser.add_argument('--base', default=None,
                        help="'auto' (default; HEAD with --hook): merge-base with origin/main if it exists, else HEAD; or any ref")
    parser.add_argument('--all', action='store_true', help='Print every hit in the tree instead of checking changed lines')
    parser.add_argument('--hook', action='store_true')
    args = parser.parse_args()
    try:
        if args.hook:
            json.load(sys.stdin)
        if args.all:
            lines = all_hits(args.root.resolve())
            print('\n'.join(lines) + f'\n{len(lines)} hit(s) in hot methods.')
            return 0
        issues = check(args.root.resolve(), git_base.default_base(args.base, args.hook))
    except (OSError, ValueError, subprocess.CalledProcessError) as error:
        print(f'Allocation check could not run: {error}', file=sys.stderr)
        return 2
    if issues:
        print('Allocation in a per-frame method (update*, render*, draw*, HOT_METHODS); see AGENTS.md:\n' + '\n'.join(issues), file=sys.stderr)
        return 2
    print('{}' if args.hook else 'Allocation check passed for changed production code.')
    return 0


if __name__ == '__main__':
    sys.exit(main())
