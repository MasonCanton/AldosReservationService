import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import ReservationDialog from './ReservationDialog';

describe('ReservationDialog', () => {
  beforeEach(() => {
    global.fetch = jest.fn();
  });

  test('submits reservation details and shows confirmation', async () => {
    global.fetch.mockResolvedValue({
      ok: true,
      status: 201,
      text: async () => JSON.stringify({ customerName: 'Avery Guest' })
    });

    render(<ReservationDialog open onClose={jest.fn()} />);
    fireEvent.change(screen.getByRole('textbox', { name: /full name/i }), { target: { value: 'Avery Guest' } });
    fireEvent.change(screen.getByRole('textbox', { name: /email/i }), { target: { value: 'avery@example.com' } });
    fireEvent.change(screen.getByRole('textbox', { name: /phone/i }), { target: { value: '2015550123' } });
    fireEvent.click(screen.getByRole('button', { name: 'Reserve table' }));

    await waitFor(() => expect(global.fetch).toHaveBeenCalledTimes(1));
    const [url, options] = global.fetch.mock.calls[0];
    const payload = JSON.parse(options.body);

    expect(url).toBe('http://localhost:8083/reservations');
    expect(options.method).toBe('POST');
    expect(payload).toMatchObject({
      customerName: 'Avery Guest',
      email: 'avery@example.com',
      phone: '2015550123',
      partySize: 4
    });
    expect(payload.date).toMatch(/^\d{4}-\d{2}-\d{2}$/);
    expect(payload.time).toBe('16:00');
    expect(await screen.findByText(/your reservation is confirmed/i)).toBeInTheDocument();
  });

  test('shows the reservation service error when a booking is rejected', async () => {
    global.fetch.mockResolvedValue({
      ok: false,
      status: 400,
      text: async () => JSON.stringify({ error: 'No available tables for this reservation' })
    });

    render(<ReservationDialog open onClose={jest.fn()} />);
    fireEvent.change(screen.getByRole('textbox', { name: /full name/i }), { target: { value: 'Avery Guest' } });
    fireEvent.change(screen.getByRole('textbox', { name: /email/i }), { target: { value: 'avery@example.com' } });
    fireEvent.change(screen.getByRole('textbox', { name: /phone/i }), { target: { value: '2015550123' } });
    fireEvent.click(screen.getByRole('button', { name: 'Reserve table' }));

    expect(await screen.findByText('No available tables for this reservation')).toBeInTheDocument();
  });
});
