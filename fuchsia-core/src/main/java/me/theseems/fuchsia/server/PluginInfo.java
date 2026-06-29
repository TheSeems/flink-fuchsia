package me.theseems.fuchsia.server;

import lombok.Value;
import lombok.experimental.Accessors;

/** Metadata about a loaded server plugin, surfaced in the /fuchsia/plugins manifest for the UI. */
@Value
@Accessors(fluent = true)
public class PluginInfo {

    String id;
    String name;
    boolean ui;
}
