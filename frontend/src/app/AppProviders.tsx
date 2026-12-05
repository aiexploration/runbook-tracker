import {QueryClient, QueryClientProvider} from '@tanstack/react-query';
import {useState, type ReactNode} from 'react';
import {ThemeProvider} from '../shared/theme/ThemeProvider';

/** App-wide providers: server-state cache and theme. */
export function AppProviders({children}: {children: ReactNode}): JSX.Element {
  const [client] = useState(
    () =>
      new QueryClient({
        defaultOptions: {queries: {staleTime: 15_000, retry: 1, refetchOnWindowFocus: true}},
      }),
  );
  return (
    <QueryClientProvider client={client}>
      <ThemeProvider>{children}</ThemeProvider>
    </QueryClientProvider>
  );
}
