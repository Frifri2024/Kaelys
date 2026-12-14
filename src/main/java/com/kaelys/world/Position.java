package com.kaelys.world;

/** Une position de bloc dans le monde. Un "record" Java : equals et hashCode sont générés tout seuls. */
public record Position(int x, int y, int z) {}