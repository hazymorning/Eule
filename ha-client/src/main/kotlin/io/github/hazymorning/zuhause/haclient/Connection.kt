package io.github.hazymorning.zuhause.haclient

/**
 * The one live link to the server. Connected: the home is live and complete. Starting: the link is up and
 * commands go through, but the server is still starting, so the home may be incomplete. Reconnecting: the
 * link is down and the client is retrying. Offline: the phone has no route.
 */
public enum class Connection { Connected, Starting, Reconnecting, Offline }
