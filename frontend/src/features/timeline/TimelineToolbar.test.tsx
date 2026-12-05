import {fireEvent, render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {describe, expect, it, vi} from 'vitest';
import {HOUR} from '../../shared/time/zones';
import type {TimelineWindow} from './layout';
import {TimelineToolbar} from './TimelineToolbar';

const NOW = Date.parse('2026-12-04T14:47:00Z');
const WIN: TimelineWindow = {
  from: Date.parse('2026-12-04T11:30:00Z'),
  to: Date.parse('2026-12-04T19:30:00Z'),
  zone: 'UTC',
  gridMinutes: 30,
};

function setup(win = WIN) {
  const onChange = vi.fn();
  render(<TimelineToolbar win={win} onChange={onChange} now={NOW} />);
  return onChange;
}

describe('TimelineToolbar', () => {
  it('shows the window in the chosen zone', () => {
    setup({...WIN, zone: 'IST'});

    expect(screen.getByLabelText('From')).toHaveValue('2026-12-04T17:00');
  });

  it('extends the window when To is moved later', () => {
    const onChange = setup();

    fireEvent.change(screen.getByLabelText('To'), {target: {value: '2026-12-05T11:30'}});

    expect(onChange).toHaveBeenCalledWith({...WIN, to: Date.parse('2026-12-05T11:30:00Z')});
  });

  it('rejects To before From without changing the window', () => {
    const onChange = setup();

    fireEvent.change(screen.getByLabelText('To'), {target: {value: '2026-12-04T10:00'}});

    expect(onChange).not.toHaveBeenCalled();
    expect(screen.getByRole('alert')).toHaveTextContent('"To" must be after "From"');
  });

  it('rejects windows longer than 7 days', () => {
    const onChange = setup();

    fireEvent.change(screen.getByLabelText('To'), {target: {value: '2026-12-20T10:00'}});

    expect(onChange).not.toHaveBeenCalled();
  });

  it('jumps to today 09:00–17:00 in the chosen zone', async () => {
    const onChange = setup();

    await userEvent.click(screen.getByRole('button', {name: 'Today 09:00–17:00'}));

    const from = Date.parse('2026-12-04T09:00:00Z');
    expect(onChange).toHaveBeenCalledWith({...WIN, from, to: from + 8 * HOUR});
  });

  it('changes zone and grid size', async () => {
    const onChange = setup();

    await userEvent.selectOptions(screen.getByLabelText('Timezone'), 'EST');
    await userEvent.selectOptions(screen.getByLabelText('Grid'), '15');

    expect(onChange).toHaveBeenCalledWith({...WIN, zone: 'EST'});
    expect(onChange).toHaveBeenCalledWith({...WIN, gridMinutes: 15});
  });
});
