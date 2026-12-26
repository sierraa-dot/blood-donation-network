import { HttpInterceptorFn } from '@angular/common/http';

const SESSION_KEY = 'bdn.session';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const serializedSession = localStorage.getItem(SESSION_KEY);
  if (!serializedSession) return next(request);

  try {
    const session = JSON.parse(serializedSession) as { accessToken?: string };
    if (!session.accessToken) return next(request);
    return next(request.clone({
      setHeaders: { Authorization: `Bearer ${session.accessToken}` },
    }));
  } catch {
    localStorage.removeItem(SESSION_KEY);
    return next(request);
  }
};
