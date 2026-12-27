import { HttpErrorResponse } from '@angular/common/http';

export function errorMessage(error: unknown, fallback: string): string {
  if (error instanceof HttpErrorResponse) {
    switch (error.status) {
      case 401:
        return 'Votre session a expiré. Veuillez vous reconnecter.';
      case 403:
        return 'Vous n’avez pas l’autorisation d’effectuer cette action.';
      case 409:
        return 'Cette action ne peut pas être effectuée car la situation a changé. Actualisez la page et réessayez.';
      case 500:
        return 'Une erreur est survenue sur le serveur. Veuillez réessayer plus tard.';
    }

    const body = error.error as { message?: unknown; error?: unknown } | null;
    if (typeof body?.message === 'string') return body.message;
    if (typeof body?.error === 'string') return body.error;
    if (error.status === 0) return 'Impossible de joindre le serveur. Vérifiez votre connexion.';
  }
  return fallback;
}
