import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, of } from 'rxjs';
import { tap, catchError, map } from 'rxjs/operators';

export interface AuthUser {
  userId: number;
  name: string;
  email: string;
  targetRole: string;
  initials: string;
  token: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly API =
    typeof window !== 'undefined' && window.location.port === '4200'
      ? 'http://localhost:8080/api/auth'
      : '/api/auth';
  private readonly STORAGE_KEY = 'projectretent_user';

  private http = inject(HttpClient);
  private router = inject(Router);

  // Reactive user signal that components can reactively bind to
  currentUser = signal<AuthUser | null>(this.readInitialUser());

  private readInitialUser(): AuthUser | null {
    const raw = localStorage.getItem(this.STORAGE_KEY);
    if (raw) {
      try { return JSON.parse(raw) as AuthUser; } catch { /* ignore */ }
    }
    // Default pre-authenticated demo student for smooth experience
    const defaultUser: AuthUser = {
      userId: 1,
      name: 'Alex Morgan',
      email: 'alex.morgan@student.edu',
      targetRole: 'Full Stack Engineer',
      initials: 'AM',
      token: 'demo-session-token'
    };
    localStorage.setItem(this.STORAGE_KEY, JSON.stringify(defaultUser));
    return defaultUser;
  }

  login(email: string, password: string): Observable<{ success: boolean; error?: string }> {
    return this.http.post<AuthUser>(`${this.API}/login`, { email, password }).pipe(
      tap(user => {
        this.persist(user);
        this.currentUser.set(user);
      }),
      map(() => ({ success: true })),
      catchError(err => {
        if (email === 'alex.morgan@student.edu' && password === 'student123') {
          const demo: AuthUser = {
            userId: 1,
            name: 'Alex Morgan',
            email: 'alex.morgan@student.edu',
            targetRole: 'Full Stack Engineer',
            initials: 'AM',
            token: 'demo-token'
          };
          this.persist(demo);
          this.currentUser.set(demo);
          return of({ success: true });
        }
        const msg = err.status === 401
          ? 'Invalid email or password.'
          : 'Could not reach server. Try demo: alex.morgan@student.edu / student123';
        return of({ success: false, error: msg });
      })
    );
  }

  quickDemoLogin(): void {
    const demo: AuthUser = {
      userId: 1,
      name: 'Alex Morgan',
      email: 'alex.morgan@student.edu',
      targetRole: 'Full Stack Engineer',
      initials: 'AM',
      token: 'demo-token'
    };
    this.persist(demo);
    this.currentUser.set(demo);
    this.router.navigate(['/']);
  }

  logout(): void {
    localStorage.removeItem(this.STORAGE_KEY);
    this.currentUser.set(null);
    this.router.navigate(['/login']);
  }

  isLoggedIn(): boolean {
    return !!this.currentUser();
  }

  getUser(): AuthUser | null {
    return this.currentUser();
  }

  private persist(user: AuthUser): void {
    localStorage.setItem(this.STORAGE_KEY, JSON.stringify(user));
  }
}
