import { useEffect, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Paper,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
  Dialog,
  DialogTitle,
  DialogContent,
  DialogActions,
  TextField,
  MenuItem
} from '@mui/material';
import { Refresh } from '@mui/icons-material';

const reservationApiUrl = (
  process.env.REACT_APP_RESERVATION_API_URL || 'http://localhost:8083'
).replace(/\/+$/, '');

function Reservations() {
  const [reservations, setReservations] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [editOpen, setEditOpen] = useState(false);
  const [selectedReservation, setSelectedReservation] = useState(null);

  const fetchReservations = async () => {
    try {
      setLoading(true);
      setError('');

      const response = await fetch(`${reservationApiUrl}/reservations`);

      if (!response.ok) {
        throw new Error('Could not retrieve reservations.');
      }

      const data = await response.json();
      setReservations(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

const handleEdit = (reservation) => {
  setSelectedReservation({ ...reservation });
  setEditOpen(true);
};
const handleEditChange = (event) => {
  const { name, value } = event.target;

  setSelectedReservation((previous) => ({
    ...previous,
    [name]: value
  }));
};

const handleSaveEdit = async () => {
  try {
    const response = await fetch(
      `${reservationApiUrl}/reservations/${selectedReservation.id}`,
      {
        method: 'PUT',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify(selectedReservation)
      }
    );

    if (!response.ok) {
      const data = await response.json();
      throw new Error(data.error || 'Could not update reservation.');
    }

    setEditOpen(false);
    setSelectedReservation(null);

    await fetchReservations();

  } catch (err) {
    setError(err.message);
  }
};

const handleDelete = async (id) => {
    const confirmed = window.confirm(
        'Are you sure you want to delete this reservation?'
    );

    if (!confirmed) {
        return;
    }

    try {
        const response = await fetch(
        `${reservationApiUrl}/reservations/${id}`,
        { method: 'DELETE' }
        );

        if (!response.ok) {
        throw new Error('Could not delete reservation.');
        }

        // Refresh the reservation list
        fetchReservations();

    } catch (err) {
        setError(err.message);
    }
    };

  useEffect(() => {
    fetchReservations();
  }, []);

  
return (
  <Box sx={{ maxWidth: 1200, mx: 'auto', p: { xs: 2, md: 4 } }}>
    {/* Dashboard heading */}
    <Box
      sx={{
        display: 'flex',
        justifyContent: 'space-between',
        alignItems: 'center',
        mb: 3
      }}
    >
      <Box>
        <Typography variant="h4" fontWeight="bold">
          Reservations
        </Typography>
        <Typography color="text.secondary">
          Manage restaurant reservations
        </Typography>
      </Box>

      <Button
        variant="outlined"
        startIcon={<Refresh />}
        onClick={fetchReservations}
        disabled={loading}
      >
        Refresh
      </Button>
    </Box>

    {/* Loading and error messages */}
    {loading && (
      <Box sx={{ display: 'flex', justifyContent: 'center', p: 5 }}>
        <CircularProgress />
      </Box>
    )}

    {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

    {/* Reservation table */}
    {!loading && !error && (
      <TableContainer component={Paper} elevation={2}>
        <Table>
          <TableHead>
            <TableRow sx={{ bgcolor: '#f5f5f5' }}>
              <TableCell><strong>Customer</strong></TableCell>
              <TableCell><strong>Contact</strong></TableCell>
              <TableCell><strong>Date</strong></TableCell>
              <TableCell><strong>Time</strong></TableCell>
              <TableCell align="center"><strong>Guests</strong></TableCell>
              <TableCell align="center"><strong>Table</strong></TableCell>
              <TableCell align="center"><strong>Actions</strong></TableCell>
            </TableRow>
          </TableHead>

          <TableBody>
            {reservations.length === 0 ? (
              <TableRow>
                <TableCell colSpan={7} align="center">
                  No reservations found.
                </TableCell>
              </TableRow>
            ) : (
              reservations.map((reservation) => (
                <TableRow key={reservation.id} hover>
                  <TableCell>
                    <Typography fontWeight="medium">
                      {reservation.customerName}
                    </Typography>
                  </TableCell>

                  <TableCell>
                    <Typography variant="body2">
                      {reservation.email}
                    </Typography>
                    <Typography variant="body2" color="text.secondary">
                      {reservation.phone}
                    </Typography>
                  </TableCell>

                  <TableCell>{reservation.date}</TableCell>
                  <TableCell>{reservation.time}</TableCell>
                  <TableCell align="center">{reservation.partySize}</TableCell>
                  <TableCell align="center">{reservation.tableNumber}</TableCell>

                    <TableCell align="center">
                    <Box sx={{ display: 'flex', gap: 1, justifyContent: 'center' }}>
                        <Button
                        color="primary"
                        variant="outlined"
                        size="small"
                        onClick={() => handleEdit(reservation)}
                        >
                        Edit
                        </Button>

                        <Button
                        color="error"
                        variant="outlined"
                        size="small"
                        onClick={() => handleDelete(reservation.id)}
                        >
                        Delete
                        </Button>
                    </Box>
                    </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </TableContainer>
    )}

    {/* Edit Reservation Dialog */}
    <Dialog
      open={editOpen}
      onClose={() => setEditOpen(false)}
      fullWidth
      maxWidth="sm"
    >
      <DialogTitle>Edit Reservation</DialogTitle>

      <DialogContent>
        {selectedReservation && (
          <Box sx={{ display: 'flex', flexDirection: 'column', gap: 2, mt: 1 }}>

            <TextField
              label="Customer Name"
              name="customerName"
              value={selectedReservation.customerName}
              onChange={handleEditChange}
              fullWidth
            />

            <TextField
              label="Email"
              name="email"
              type="email"
              value={selectedReservation.email}
              onChange={handleEditChange}
              fullWidth
            />

            <TextField
              label="Phone"
              name="phone"
              value={selectedReservation.phone}
              onChange={handleEditChange}
              fullWidth
            />

            <TextField
              select
              label="Party Size"
              name="partySize"
              value={selectedReservation.partySize}
              onChange={handleEditChange}
              fullWidth
            >
              <MenuItem value={4}>4 Guests</MenuItem>
              <MenuItem value={5}>5 Guests</MenuItem>
              <MenuItem value={6}>6 Guests</MenuItem>
            </TextField>

            <TextField
              label="Date"
              name="date"
              type="date"
              value={selectedReservation.date}
              onChange={handleEditChange}
              InputLabelProps={{ shrink: true }}
              fullWidth
            />

            <TextField
              label="Time"
              name="time"
              type="time"
              value={selectedReservation.time}
              onChange={handleEditChange}
              InputLabelProps={{ shrink: true }}
              fullWidth
            />

          </Box>
        )}
      </DialogContent>

      <DialogActions sx={{ p: 2 }}>
        <Button onClick={() => setEditOpen(false)} color="inherit">
          Cancel
        </Button>

        <Button
          onClick={handleSaveEdit}
          variant="contained"
          disabled={!selectedReservation}
        >
          Save Changes
        </Button>
      </DialogActions>
    </Dialog>

  </Box>
);

}

export default Reservations;