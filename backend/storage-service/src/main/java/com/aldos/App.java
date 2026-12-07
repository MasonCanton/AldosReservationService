package com.aldos;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.List;

public class App {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static void main(String[] args) throws IOException {

        HttpServer server = HttpServer.create(new InetSocketAddress(8084), 0);

        // Health check
        server.createContext("/health", (exchange) -> {

            String response = """
                {
                    "status": "running",
                    "service": "storage-service"
                }
                """;

            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.getBytes().length);

            try (OutputStream output = exchange.getResponseBody()) {
                output.write(response.getBytes());
            }
        });

        // Storage endpoints
        server.createContext("/storage/reservations", (exchange) -> {

            try {

                // GET: Retrieve all reservations
                if (exchange.getRequestMethod().equalsIgnoreCase("GET")) {

                    List<Reservation> reservations = StorageService.getReservations();

                    String response = objectMapper.writeValueAsString(reservations);

                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, response.getBytes().length);

                    try (OutputStream output = exchange.getResponseBody()) {
                        output.write(response.getBytes());
                    }

                    return;
                }

                // POST: Save a reservation
                if (exchange.getRequestMethod().equalsIgnoreCase("POST")) {

                    Reservation reservation = objectMapper.readValue(
                        exchange.getRequestBody(),
                        Reservation.class
                    );

                    StorageService.saveReservation(reservation);

                    String response = """
                        {"message": "Reservation saved successfully"}
                        """;

                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(201, response.getBytes().length);

                    try (OutputStream output = exchange.getResponseBody()) {
                        output.write(response.getBytes());
                    }

                    return;
                }
                // PUT: Update an existing reservation
                if (exchange.getRequestMethod().equalsIgnoreCase("PUT")) {

                    String path = exchange.getRequestURI().getPath();
                    String id = path.substring("/storage/reservations/".length());

                    Reservation reservation = objectMapper.readValue(
                        exchange.getRequestBody(),
                        Reservation.class
                    );

                    // Make sure the URL ID and reservation ID match
                    reservation.setId(id);

                    boolean updated = StorageService.updateReservation(reservation);

                    if (!updated) {
                        String response = """
                            {"error": "Reservation not found"}
                            """;

                        exchange.getResponseHeaders().set("Content-Type", "application/json");
                        exchange.sendResponseHeaders(404, response.getBytes().length);

                        try (OutputStream output = exchange.getResponseBody()) {
                            output.write(response.getBytes());
                        }

                        return;
                    }

                    String response = """
                        {"message": "Reservation updated successfully"}
                        """;

                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, response.getBytes().length);

                    try (OutputStream output = exchange.getResponseBody()) {
                        output.write(response.getBytes());
                    }

                    return;
                }

                // DELETE: Delete a reservation
                if (exchange.getRequestMethod().equalsIgnoreCase("DELETE")) {

                    String path = exchange.getRequestURI().getPath();
                    String id = path.substring("/storage/reservations/".length());

                    boolean removed = StorageService.deleteReservation(id);

                    if (!removed) {
                        String response = """
                            {"error": "Reservation not found"}
                            """;

                        exchange.getResponseHeaders().set("Content-Type", "application/json");
                        exchange.sendResponseHeaders(404, response.getBytes().length);

                        try (OutputStream output = exchange.getResponseBody()) {
                            output.write(response.getBytes());
                        }

                        return;
                    }

                    String response = """
                        {"message": "Reservation deleted successfully"}
                        """;

                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, response.getBytes().length);

                    try (OutputStream output = exchange.getResponseBody()) {
                        output.write(response.getBytes());
                    }

                    return;
                }

                exchange.sendResponseHeaders(405, -1);

            } catch (Exception e) {

                String response = """
                    {"error": "Storage service error"}
                    """;

                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(500, response.getBytes().length);

                try (OutputStream output = exchange.getResponseBody()) {
                    output.write(response.getBytes());
                }
            }
        });

        server.start();

        System.out.println("Storage Service running on port 8084");
    }
}