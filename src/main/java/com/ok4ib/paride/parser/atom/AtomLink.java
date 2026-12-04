package com.ok4ib.paride.parser.atom;

public record AtomLink(
        String href,
        String rel,
        String type,
        String hreflang
) {}
