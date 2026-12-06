import { useEffect, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  IconButton,
  MenuItem,
  TextField,
  Typography
} from '@mui/material';
import { Close, EventAvailable } from '@mui/icons-material';

const reservationApiUrl = (
  process.env.REACT_APP_RESERVATION_API_URL || 'http://localhost:8083'
).replace(/\/+$/, '');

const reservationTimes = Array.from({ length: 11 }, (_, index) => {
  const minutesAfterOpening = index * 30;
  const hour = 16 + Math.floor(minutesAfterOpening / 60);
  const minute = minutesAfterOpening % 60;

  return `${String(hour).padStart(2, '0')}:${String(minute).padStart(2, '0')}`;
});

function getTodayDate() {
  const today = new Date();
  const year = today.getFullYear();
  const month = String(today.getMonth() + 1).padStart(2, '0');
  const day = String(today.getDate()).padStart(2, '0');

  return `${year}-${month}-${day}`;
}

function createEmptyReservation() {
  return {
    customerName: '',
    email: '',
    phone: '',
    partySize: 4,
    date: getTodayDate(),
    time: reservationTimes[0]
  };
}

export default function ReservationDialog({ open, onClose }) {
  const [reservation, setReservation] = useState(createEmptyReservation);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [confirmation, setConfirmation] = useState(null);

  useEffect(() => {
    if (open) {
      setReservation(createEmptyReservation());
      setSubmitting(false);
      setError('');
      setConfirmation(null);
    }
  }, [open]);

  const handleClose = () => {
    if (!submitting) {
      onClose();
    }
  };

  const handleChange = (event) => {
    const { name, value } = event.target;
    setReservation((current) => ({ ...current, [name]: value }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setSubmitting(true);
    setError('');

    try {
      const response = await fetch(`${reservationApiUrl}/reservations`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          ...reservation,
          partySize: Number(reservation.partySize)
        })
      });
      const responseBody = await response.text();
      let result = {};

      if (responseBody) {
        try {
          const parsedResult = JSON.parse(responseBody);
          if (parsedResult && typeof parsedResult === 'object') {
            result = parsedResult;
          }
        } catch {
          result = {};
        }
      }

      if (!response.ok) {
        setError(
          result.error ||
          `We couldn't complete your reservation (error ${response.status}). Please try another time or call us at 201.891.2618.`
        );
        return;
      }

      setConfirmation(result);
    } catch {
      setError('We could not connect to the reservation service. Please try again or call us at 201.891.2618.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Dialog
      open={open}
      onClose={handleClose}
      fullWidth
      maxWidth="sm"
      aria-labelledby="reservation-dialog-title"
    >
      <DialogTitle
        id="reservation-dialog-title"
        sx={{ display: 'flex', alignItems: 'center', pr: 1.5, color: '#a02323' }}
      >
        <EventAvailable sx={{ mr: 1, color: '#cf2e2e' }} />
        {confirmation ? 'Reservation confirmed' : 'Make a reservation'}
        <IconButton
          aria-label="Close reservation dialog"
          onClick={handleClose}
          disabled={submitting}
          sx={{ ml: 'auto' }}
        >
          <Close />
        </IconButton>
      </DialogTitle>

      {confirmation ? (
        <>
          <DialogContent>
            <Alert severity="success" sx={{ mt: 1 }}>
              Thank you, {confirmation.customerName || reservation.customerName}. Your reservation is confirmed.
            </Alert>
            <Typography sx={{ mt: 2 }}>
              {reservation.date} at {reservation.time} for {reservation.partySize}{' '}
              {Number(reservation.partySize) === 1 ? 'guest' : 'guests'}.
            </Typography>
          </DialogContent>
          <DialogActions sx={{ px: 3, pb: 2 }}>
            <Button variant="contained" onClick={onClose} sx={{ bgcolor: '#cf2e2e' }}>
              Done
            </Button>
          </DialogActions>
        </>
      ) : (
        <Box component="form" onSubmit={handleSubmit}>
          <DialogContent>
            <Typography color="text.secondary" sx={{ mb: 2 }}>
              Join us for dinner. Online reservations are available for parties of 4–6.
            </Typography>

            {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

            <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, gap: 2 }}>
              <TextField
                autoFocus
                required
                fullWidth
                label="Full name"
                name="customerName"
                value={reservation.customerName}
                onChange={handleChange}
                autoComplete="name"
              />
              <TextField
                required
                fullWidth
                type="email"
                label="Email"
                name="email"
                value={reservation.email}
                onChange={handleChange}
                autoComplete="email"
              />
              <TextField
                required
                fullWidth
                type="tel"
                label="Phone"
                name="phone"
                value={reservation.phone}
                onChange={handleChange}
                autoComplete="tel"
              />
              <TextField
                required
                fullWidth
                select
                label="Party size"
                name="partySize"
                value={reservation.partySize}
                onChange={handleChange}
              >
                {[4, 5, 6].map((size) => (
                  <MenuItem key={size} value={size}>{size} guests</MenuItem>
                ))}
              </TextField>
              <TextField
                required
                fullWidth
                type="date"
                label="Date"
                name="date"
                value={reservation.date}
                onChange={handleChange}
                inputProps={{ min: getTodayDate() }}
                InputLabelProps={{ shrink: true }}
              />
              <TextField
                required
                fullWidth
                select
                label="Time"
                name="time"
                value={reservation.time}
                onChange={handleChange}
              >
                {reservationTimes.map((time) => (
                  <MenuItem key={time} value={time}>
                    {new Date(`2000-01-01T${time}:00`).toLocaleTimeString([], {
                      hour: 'numeric',
                      minute: '2-digit'
                    })}
                  </MenuItem>
                ))}
              </TextField>
            </Box>
            <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 2 }}>
              For parties outside this size, please call us at 201.891.2618.
            </Typography>
          </DialogContent>
          <DialogActions sx={{ px: 3, pb: 2 }}>
            <Button onClick={handleClose} disabled={submitting} color="inherit">
              Cancel
            </Button>
            <Button
              type="submit"
              variant="contained"
              disabled={submitting}
              sx={{ bgcolor: '#cf2e2e', '&:hover': { bgcolor: '#a02323' } }}
            >
              {submitting ? <CircularProgress size={24} color="inherit" /> : 'Reserve table'}
            </Button>
          </DialogActions>
        </Box>
      )}
    </Dialog>
  );
}
