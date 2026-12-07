
package com.aldos;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

public class App {


    private static final ObjectMapper objectMapper = new ObjectMapper();

    private static final List<Table> tables = new ArrayList<>();
    private static final List<Reservation> reservations = new ArrayList<>();
    private static final HttpClient httpClient = HttpClient.newHttpClient();
    private static final String STORAGE_URL ="http://localhost:8084/storage/reservations";
    private static final String ALLOWED_ORIGIN =
        System.getenv().getOrDefault("RESERVATION_ALLOWED_ORIGIN", "*");


    public static void main(String[] args) throws IOException, InterruptedException {

        // Create an HTTP server on port 8083
        HttpServer server = HttpServer.create(new InetSocketAddress(8083), 0);


        // Create a health endpoint
        server.createContext("/health", (exchange) -> {

            addReservationCorsHeaders(exchange);

            String response = """
                {
                    "status": "running",
                    "service": "reservation-service"
                }
                """;

            exchange.getResponseHeaders().set("Content-Type", "application/json");

            exchange.sendResponseHeaders(200, response.getBytes().length);

            try (OutputStream output = exchange.getResponseBody()) {
                output.write(response.getBytes());
            }
        });

        server.createContext("/availability", exchange -> {

            addReservationCorsHeaders(exchange);

            if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            try {
                String query = exchange.getRequestURI().getQuery();

                if (query == null || query.isBlank()) {
                    throw new IllegalArgumentException("Missing query parameters");
                }
                Map<String, String> params = Arrays.stream(query.split("&"))
                        .map(param -> param.split("="))
                        .collect(Collectors.toMap(
                                param -> param[0],
                                param -> param[1]
                        ));

                String date = params.get("date");
                String time = params.get("time");
                int partySize = Integer.parseInt(params.get("partySize"));

                List<Table> availableTables = getAvailableTables(date, time, partySize);

                String response = objectMapper.writeValueAsString(availableTables);

                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, response.getBytes().length);

                try (OutputStream output = exchange.getResponseBody()) {
                    output.write(response.getBytes());
                }

            } catch (Exception e) {
                String response = "{\"error\":\"Invalid availability request\"}";
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(400, response.getBytes().length);

                try (OutputStream output = exchange.getResponseBody()) {
                    output.write(response.getBytes());
                }
            }
        });

        server.createContext("/reservations", (exchange) -> {

            addReservationCorsHeaders(exchange);

            if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

        // Handle GET requests
        if (exchange.getRequestMethod().equalsIgnoreCase("GET")) {

            String response = objectMapper.writeValueAsString(reservations);

            exchange.getResponseHeaders().set(
                "Content-Type", "application/json"
            );

            exchange.sendResponseHeaders(200, response.getBytes().length);

            try (OutputStream output = exchange.getResponseBody()) {
                output.write(response.getBytes());
            }

            return;
        }

        if (exchange.getRequestMethod().equalsIgnoreCase("DELETE")) {

            String path = exchange.getRequestURI().getPath();

            // Extract the reservation ID from the URL
            String id = path.substring("/reservations/".length());

            synchronized (reservations) {

                Reservation reservationToRemove = null;

                // Find the reservation with the matching ID
                for (Reservation reservation : reservations) {
                    if (reservation.getId().equals(id)) {
                        reservationToRemove = reservation;
                        break;
                    }
                }

                // Check whether the reservation exists
                if (reservationToRemove == null) {
                    String response = "{\"error\":\"Reservation not found\"}";

                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(404, response.getBytes().length);

                    try (OutputStream output = exchange.getResponseBody()) {
                        output.write(response.getBytes());
                    }

                    return;
                }

                try {
                    deleteReservationFromStorage(id);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();

                    exchange.sendResponseHeaders(500, -1);
                    return;
                } catch (IOException e) {
                    exchange.sendResponseHeaders(503, -1);
                    return;
                }

                reservations.remove(reservationToRemove);
            }

            String response = "{\"message\":\"Reservation successfully cancelled\"}";

            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.getBytes().length);

            try (OutputStream output = exchange.getResponseBody()) {
                output.write(response.getBytes());
            }

            return;
        }

    // PUT: Update an existing reservation
    if (exchange.getRequestMethod().equalsIgnoreCase("PUT")) {

        System.out.println("PUT REQUEST RECEIVED");
        String path = exchange.getRequestURI().getPath();
        String id = path.substring("/reservations/".length());

        Reservation incoming = objectMapper.readValue(
            exchange.getRequestBody(),
            Reservation.class
        );

        synchronized (reservations) {

            int existingIndex = -1;

            for (int i = 0; i < reservations.size(); i++) {
                if (reservations.get(i).getId().equals(id)) {
                    existingIndex = i;
                    break;
                }
            }

            if (existingIndex == -1) {
                String response = "{\"error\":\"Reservation not found\"}";
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(404, response.getBytes().length);

                try (OutputStream output = exchange.getResponseBody()) {
                    output.write(response.getBytes());
                }
                return;
            }

            try {
                validateReservation(incoming);

                int tableNumber = assignTableForUpdate(incoming, id);

                Reservation updatedReservation = new Reservation(
                    id,
                    incoming.getCustomerName(),
                    incoming.getEmail(),
                    incoming.getPhone(),
                    incoming.getPartySize(),
                    incoming.getDate(),
                    incoming.getTime()
                );

                updatedReservation.setTableNumber(tableNumber);

                updateReservationInStorage(updatedReservation);

                reservations.set(existingIndex, updatedReservation);

            } catch (IllegalArgumentException e) {
                String response = "{\"error\":\"" + e.getMessage() + "\"}";
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(400, response.getBytes().length);

                try (OutputStream output = exchange.getResponseBody()) {
                    output.write(response.getBytes());
                }
                return;

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                exchange.sendResponseHeaders(500, -1);
                return;

            } catch (IOException e) {
                exchange.sendResponseHeaders(503, -1);
                return;
            }
        }

        String response = "{\"message\":\"Reservation updated successfully\"}";
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, response.getBytes().length);

        try (OutputStream output = exchange.getResponseBody()) {
            output.write(response.getBytes());
        }

        return;
    }


        // Only allow POST requests otherwise
        if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
            exchange.sendResponseHeaders(405, -1);
            return;
        }

        addReservationCorsHeaders(exchange);

    try {
        synchronized(reservations){
            // Read the JSON request and convert it into a Reservation
            Reservation reservation = objectMapper.readValue(
                exchange.getRequestBody(),
                Reservation.class
            );

            validateReservation(reservation);

            // Generate a unique ID
            String id = UUID.randomUUID().toString();

            int assignedTable = assignTable(reservation);

            // Create a new reservation with the generated ID
            Reservation savedReservation = new Reservation(
                id,
                reservation.getCustomerName(),
                reservation.getEmail(),
                reservation.getPhone(),
                reservation.getPartySize(),
                reservation.getDate(),
                reservation.getTime()
            );

            savedReservation.setTableNumber(assignedTable);

            // Save the reservation in memory
            saveReservationToStorage(savedReservation);
            reservations.add(savedReservation);

            // Convert the saved reservation back into JSON
            String response = objectMapper.writeValueAsString(savedReservation);

            exchange.getResponseHeaders().set(
                "Content-Type", "application/json"
            );

            exchange.sendResponseHeaders(201, response.getBytes().length);

            try (OutputStream output = exchange.getResponseBody()) {
                output.write(response.getBytes());
            }
        }
    }   catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            String response = "{\"error\":\"Request interrupted\"}";
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(500, response.getBytes().length);

            try (OutputStream output = exchange.getResponseBody()) {
                output.write(response.getBytes());
            }

        } catch (IOException e) {
            String response = "{\"error\":\"Storage Service unavailable\"}";
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(503, response.getBytes().length);

            try (OutputStream output = exchange.getResponseBody()) {
                output.write(response.getBytes());
            }

        } catch (Exception e) {
            String response = "{\"error\":\"Invalid reservation data\"}";
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(400, response.getBytes().length);

            try (OutputStream output = exchange.getResponseBody()) {
                output.write(response.getBytes());
            }
        }
    });
        //all the tables in the restaurant
        tables.add(new Table(1, 2));
        tables.add(new Table(2, 2));

        tables.add(new Table(3, 4));
        tables.add(new Table(4, 4));
        tables.add(new Table(5, 4));
        tables.add(new Table(6, 4));

        tables.add(new Table(7, 6));
        tables.add(new Table(8, 6));
        tables.add(new Table(9, 6));
        tables.add(new Table(10, 6));
        loadReservationsFromStorage();

        server.start();

        System.out.println("Reservation Service running on port 8083");
    }

    private static void addReservationCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Origin",
            "http://localhost:3000"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Methods",
            "GET, POST, PUT, DELETE, OPTIONS"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Headers",
            "Content-Type"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Max-Age",
            "600"
        );
    }

    private static void validateReservation(Reservation reservation) {

        // Check that required date and time fields exist
        if (reservation.getDate() == null || reservation.getDate().isBlank()
                || reservation.getTime() == null || reservation.getTime().isBlank()) {
            throw new IllegalArgumentException("Date and time are required");
        }

        // Check party size
        if (reservation.getPartySize() < 4 || reservation.getPartySize() > 6) {
            throw new IllegalArgumentException("Party size must be between 4 and 6");
        }

        // Convert the date and time strings into Java date/time objects
        LocalDate date = LocalDate.parse(reservation.getDate());
        LocalTime time = LocalTime.parse(reservation.getTime());

        // Check restaurant operating hours
        LocalTime openingTime = LocalTime.of(16, 0);
        LocalTime closingTime = LocalTime.of(23, 0);

        if (time.isBefore(openingTime)) {
            throw new IllegalArgumentException("Restaurant opens at 4:00 PM");
        }

        // Reservations last 120 minutes
        LocalTime reservationEnd = time.plusMinutes(120);

        if (reservationEnd.isAfter(closingTime)) {
            throw new IllegalArgumentException("Reservation must finish by 11:00 PM");
        }

        // Prevent reservations in the past
        LocalDateTime reservationDateTime = LocalDateTime.of(date, time);

        if (reservationDateTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Cannot make a reservation in the past");
        }
    }

    private static synchronized int assignTable(Reservation reservation){
        LocalDate reservationDate = LocalDate.parse(reservation.getDate());
        LocalTime reservationStart = LocalTime.parse(reservation.getTime());
        LocalTime reservationEnd = reservationStart.plusMinutes(120);

        for(Table table: tables){
            if(table.getCapacity() < reservation.getPartySize()){
                continue;
            }

            boolean available = true;

            for (Reservation existing : reservations) {
                if(existing.getDate().equals(reservation.getDate()) && existing.getTableNumber() == table.getTableNumber()) {
                
                LocalTime existingStart = LocalTime.parse(existing.getTime());
                LocalTime existingEnd = existingStart.plusMinutes(120);
                boolean overlaps = reservationStart.isBefore(existingEnd) && existingStart.isBefore(reservationEnd);

                    if(overlaps){
                        available = false;
                        break;
                    }
                
                }
            }

            if(available){
                return table.getTableNumber();
            }
        }

        throw new IllegalArgumentException("No available tables for this reservation");
    }

    private static synchronized int assignTableForUpdate(
            Reservation reservation, String reservationId) {

        LocalTime reservationStart = LocalTime.parse(reservation.getTime());
        LocalTime reservationEnd = reservationStart.plusMinutes(120);

        for (Table table : tables) {

            if (table.getCapacity() < reservation.getPartySize()) {
                continue;
            }

            boolean available = true;

            for (Reservation existing : reservations) {

                // Ignore the reservation currently being edited
                if (existing.getId().equals(reservationId)) {
                    continue;
                }

                if (existing.getDate().equals(reservation.getDate())
                        && existing.getTableNumber() == table.getTableNumber()) {

                    LocalTime existingStart = LocalTime.parse(existing.getTime());
                    LocalTime existingEnd = existingStart.plusMinutes(120);

                    boolean overlaps = reservationStart.isBefore(existingEnd)
                            && existingStart.isBefore(reservationEnd);

                    if (overlaps) {
                        available = false;
                        break;
                    }
                }
            }

            if (available) {
                return table.getTableNumber();
            }
        }

        throw new IllegalArgumentException("No available tables for this reservation");
    }

    private static synchronized List<Table> getAvailableTables(
            String date, String time, int partySize) {

        LocalTime reservationStart = LocalTime.parse(time);
        LocalTime reservationEnd = reservationStart.plusMinutes(120);

        List<Table> availableTables = new ArrayList<>();

        for (Table table : tables) {

            if (table.getCapacity() < partySize) {
                continue;
            }

            boolean available = true;

            for (Reservation existing : reservations) {

                if (existing.getDate().equals(date)
                        && existing.getTableNumber() == table.getTableNumber()) {

                    LocalTime existingStart = LocalTime.parse(existing.getTime());
                    LocalTime existingEnd = existingStart.plusMinutes(120);

                    boolean overlaps = reservationStart.isBefore(existingEnd)
                            && existingStart.isBefore(reservationEnd);

                    if (overlaps) {
                        available = false;
                        break;
                    }
                }
            }

            if (available) {
                availableTables.add(table);
            }
        }

        return availableTables;
    }

    private static void loadReservationsFromStorage() throws IOException, InterruptedException {

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(STORAGE_URL))
            .GET()
            .build();

        HttpResponse<String> response = httpClient.send(
            request,
            HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new IOException("Could not load reservations from Storage Service");
        }

        Reservation[] storedReservations = objectMapper.readValue(
            response.body(),
            Reservation[].class
        );

        reservations.addAll(Arrays.asList(storedReservations));

        System.out.println("Loaded " + storedReservations.length + " reservations from storage");
    }
    private static void saveReservationToStorage(Reservation reservation)
            throws IOException, InterruptedException {

        String json = objectMapper.writeValueAsString(reservation);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(STORAGE_URL))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(json))
            .build();

        HttpResponse<String> response = httpClient.send(
            request,
            HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 201) {
            throw new IOException("Could not save reservation to Storage Service");
        }
    }
    private static void updateReservationInStorage(Reservation reservation)
            throws IOException, InterruptedException {

        String json = objectMapper.writeValueAsString(reservation);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(STORAGE_URL + "/" + reservation.getId()))
            .header("Content-Type", "application/json")
            .PUT(HttpRequest.BodyPublishers.ofString(json))
            .build();

        HttpResponse<String> response = httpClient.send(
            request,
            HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new IOException("Could not update reservation in Storage Service");
        }
    }

    private static void deleteReservationFromStorage(String id)
            throws IOException, InterruptedException {

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(STORAGE_URL + "/" + id))
            .DELETE()
            .build();

        HttpResponse<String> response = httpClient.send(
            request,
            HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200 && response.statusCode() != 404) {
            throw new IOException("Could not delete reservation from Storage Service");
        }
    }
}

