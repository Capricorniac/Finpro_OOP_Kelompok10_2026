package com.shatteringrealm.game.entities.projectiles;

// wall & platform behavior
public enum WallBehavior {
    DESTROY,          // destroy on any platform or wall
    DESTROY_ON_WALL,  // glide over floors, destroy on vertical walls
    BOUNCE,           // reflect off surfaces
    STICK,            // embed briefly into surface
    PASS_THROUGH      // ignore terrain
}
