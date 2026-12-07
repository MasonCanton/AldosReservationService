package com.aldos;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class StorageService {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    private static final File storageFile = new File("reservations.json");

    // Retrieve all reservations from the JSON file
    public static synchronized List<Reservation> getReservations() throws IOException {

        if (!storageFile.exists()) {
            return new ArrayList<>();
        }

        return objectMapper.readValue(
            storageFile,
            new TypeReference<List<Reservation>>() {}
        );
    }

    // Save a new reservation
    public static synchronized void saveReservation(Reservation reservation) throws IOException {

        List<Reservation> reservations = getReservations();

        reservations.add(reservation);

        objectMapper.writerWithDefaultPrettyPrinter()
            .writeValue(storageFile, reservations);
    }

    // Delete a reservation using its ID
    public static synchronized boolean deleteReservation(String id) throws IOException {

        List<Reservation> reservations = getReservations();

        boolean removed = reservations.removeIf(
            reservation -> reservation.getId().equals(id)
        );

        if (removed) {
            objectMapper.writerWithDefaultPrettyPrinter()
                .writeValue(storageFile, reservations);
        }

        return removed;
    }

// Update an existing reservation using its ID
    public static synchronized boolean updateReservation(Reservation updatedReservation) throws IOException {

        List<Reservation> reservations = getReservations();

        for (int i = 0; i < reservations.size(); i++) {

            if (reservations.get(i).getId().equals(updatedReservation.getId())) {

                reservations.set(i, updatedReservation);

                objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValue(storageFile, reservations);

                return true;
            }
        }

        return false;
    }
}