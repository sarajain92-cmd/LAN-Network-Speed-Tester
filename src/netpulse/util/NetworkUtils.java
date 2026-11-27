package netpulse.util;

import java.net.*;
import java.util.*;

/**
 * Utility for local network interface discovery and IP address resolution.
 */
public class NetworkUtils {

    /**
     * Represents a detected network interface address on this machine.
     */
    public static class InterfaceInfo {
        private final String interfaceName;
        private final String displayName;
        private final String ipAddress;
        private final boolean isLoopback;

        public InterfaceInfo(String interfaceName, String displayName, String ipAddress, boolean isLoopback) {
            this.interfaceName = interfaceName;
            this.displayName = displayName;
            this.ipAddress = ipAddress;
            this.isLoopback = isLoopback;
        }

        public String getInterfaceName() { return interfaceName; }
        public String getDisplayName() { return displayName; }
        public String getIpAddress() { return ipAddress; }
        public boolean isLoopback() { return isLoopback; }

        @Override
        public String toString() {
            return ipAddress + " (" + displayName + ")";
        }
    }

    /**
     * Discovers all active IPv4 network interface addresses on this machine.
     */
    public static List<InterfaceInfo> getLocalIPv4Addresses() {
        List<InterfaceInfo> list = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces == null) return list;

            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (!ni.isUp()) continue;

                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr instanceof Inet4Address) {
                        String ip = addr.getHostAddress();
                        list.add(new InterfaceInfo(
                                ni.getName(),
                                ni.getDisplayName(),
                                ip,
                                addr.isLoopbackAddress()
                        ));
                    }
                }
            }
        } catch (Exception e) {
            // Fallback to loopback
            list.add(new InterfaceInfo("lo", "Loopback", "127.0.0.1", true));
        }

        // Sort so non-loopback LAN addresses come first
        list.sort((a, b) -> {
            if (a.isLoopback() && !b.isLoopback()) return 1;
            if (!a.isLoopback() && b.isLoopback()) return -1;
            return a.getIpAddress().compareTo(b.getIpAddress());
        });

        return list;
    }

    /**
     * Returns the primary LAN IPv4 address (e.g. 192.168.x.x, 10.x.x.x) or loopback if none.
     */
    public static String getPrimaryLANIP() {
        List<InterfaceInfo> list = getLocalIPv4Addresses();
        for (InterfaceInfo info : list) {
            if (!info.isLoopback() && !info.getIpAddress().startsWith("169.254")) {
                return info.getIpAddress();
            }
        }
        return "127.0.0.1";
    }

    /**
     * Validates IP address or hostname.
     */
    public static boolean isValidHost(String host) {
        if (host == null || host.trim().isEmpty()) return false;
        try {
            InetAddress.getByName(host.trim());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Validates port number.
     */
    public static boolean isValidPort(int port) {
        return port >= 1024 && port <= 65535;
    }
}
