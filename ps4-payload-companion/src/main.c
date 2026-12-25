/*
 * NoorOS Companion — Safe Experimental PS4 Slim (GoldHEN) Status Payload
 * ----------------------------------------------------------------------
 * Safety guarantees:
 *   - ZERO kernel patches
 *   - ZERO hardcoded/invented firmware offsets
 *   - ZERO destructive filesystem or memory operations
 *   - Read-only TCP health/status endpoint on custom port 9095
 *
 * Compatible with POSIX socket APIs so it can be:
 *   1. Smoke-tested/compiled cleanly as a standard ELF in CI.
 *   2. Cross-compiled against a real PS4 SDK (ps4-payload-dev/sdk or
 *      OpenOrbis-PS4-Toolchain) by configuring PS4_PAYLOAD_SDK / OO_PS4_TOOLCHAIN.
 */

#include <arpa/inet.h>
#include <netinet/in.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/socket.h>
#include <unistd.h>

#ifndef STATUS_PORT
#define STATUS_PORT 9095
#endif

#ifndef MAX_PROBES
#define MAX_PROBES 16
#endif

static volatile sig_atomic_t g_running = 1;

static void handle_stop(int sig) {
    (void)sig;
    g_running = 0;
}

static void log_status(const char *msg) {
    /*
     * Optional real SDK hook:
     * When compiling with ps4-payload-dev/sdk (or OpenOrbis), you can replace
     * or extend this printf with an official SDK notification call if desired,
     * after verifying the exact header/symbol for your SDK version.
     */
    printf("[nooros-companion] %s\n", msg);
    fflush(stdout);
}

int main(void) {
    int server_fd = -1;
    int opt = 1;
    struct sockaddr_in addr;
    const char *reply =
        "{\"app\":\"nooros-ps4-companion\","
        "\"version\":\"0.1.0-exp\","
        "\"status\":\"ok\","
        "\"port\":9095,"
        "\"mode\":\"safe-readonly\"}\n";

    signal(SIGINT, handle_stop);
    signal(SIGTERM, handle_stop);

    log_status("starting safe read-only status probe on TCP port 9095");

    server_fd = socket(AF_INET, SOCK_STREAM, 0);
    if (server_fd < 0) {
        log_status("error: failed to create TCP socket");
        return 1;
    }

    (void)setsockopt(server_fd, SOL_SOCKET, SO_REUSEADDR, &opt, sizeof(opt));

    memset(&addr, 0, sizeof(addr));
    addr.sin_family = AF_INET;
    addr.sin_addr.s_addr = htonl(INADDR_ANY);
    addr.sin_port = htons(STATUS_PORT);

    if (bind(server_fd, (struct sockaddr *)&addr, sizeof(addr)) < 0) {
        log_status("error: bind failed (port 9095 may already be in use)");
        close(server_fd);
        return 1;
    }

    if (listen(server_fd, 4) < 0) {
        log_status("error: listen failed");
        close(server_fd);
        return 1;
    }

    log_status("listening cleanly; will auto-exit after 16 status checks");

    int served = 0;
    while (g_running && served < MAX_PROBES) {
        struct sockaddr_in client_addr;
        socklen_t client_len = sizeof(client_addr);
        int client_fd = accept(server_fd, (struct sockaddr *)&client_addr, &client_len);
        if (client_fd < 0) {
            if (!g_running) {
                break;
            }
            continue;
        }

        (void)send(client_fd, reply, strlen(reply), 0);
        close(client_fd);
        served++;
        log_status("responded with JSON health status");
    }

    close(server_fd);
    log_status("stopped cleanly (no console state modified)");
    return 0;
}
