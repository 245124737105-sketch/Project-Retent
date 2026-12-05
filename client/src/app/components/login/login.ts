import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, CommonModule],
  template: `
    <div class="login-bg">
      <!-- Animated gradient blobs -->
      <div class="blob blob-1"></div>
      <div class="blob blob-2"></div>
      <div class="blob blob-3"></div>

      <div class="login-card">
        <!-- Logo -->
        <div class="brand">
          <div class="logo-icon">R</div>
          <div>
            <div class="logo-text">Project<span class="accent">Retent</span></div>
            <div class="logo-sub">Skill Diagnosis &amp; Recovery Engine</div>
          </div>
        </div>

        <h1 class="heading">Welcome back</h1>
        <p class="subheading">Sign in to continue your skill recovery journey</p>

        <!-- Error banner -->
        <div class="error-banner" *ngIf="error()">
          <span></span> {{ error() }}
        </div>

        <!-- Demo hint -->
        <div class="demo-hint" *ngIf="showHint()">
          <strong>Demo credentials:</strong><br>
          Email: <code>alex.morgan&#64;student.edu</code><br>
          Password: <code>student123</code>
        </div>

        <form (ngSubmit)="onSubmit()" #loginForm="ngForm">
          <div class="field">
            <label for="email">Email address</label>
            <input
              id="email"
              type="email"
              name="email"
              [(ngModel)]="email"
              required
              placeholder="you@university.edu"
              [class.invalid]="emailTouched && !email"
              (blur)="emailTouched = true"
            />
          </div>

          <div class="field">
            <label for="password">
              Password
              <button type="button" class="forgot-link" (click)="toggleHint()">
                Use demo account?
              </button>
            </label>
            <div class="pw-wrap">
              <input
                id="password"
                [type]="showPw() ? 'text' : 'password'"
                name="password"
                [(ngModel)]="password"
                required
                placeholder="Enter password"
                [class.invalid]="pwTouched && !password"
                (blur)="pwTouched = true"
              />
              <button type="button" class="eye-btn" (click)="togglePw()" style="font-size: 0.75rem; color: #94a3b8;">
                {{ showPw() ? 'Hide' : 'Show' }}
              </button>
            </div>
          </div>

          <div class="remember-row">
            <label class="checkbox-label">
              <input type="checkbox" [(ngModel)]="rememberMe" name="rememberMe" />
              Remember me
            </label>
          </div>

          <button
            type="submit"
            class="btn-login"
            [disabled]="loading() || !email || !password"
          >
            <span *ngIf="!loading()">Sign In </span>
            <span *ngIf="loading()" class="spinner"></span>
          </button>

          <div style="text-align: center; margin: 1rem 0 0.5rem 0; font-size: 0.8rem; color: #64748b;">
            or </div>

          <button
            type="button"
            class="btn-quick-demo"
            (click)="onQuickDemo()"
          >
            One-Click Demo Sign In (Alex Morgan)
          </button>
        </form>

        <div class="footer-note">
          ProjectRetent Academic Skill Recovery Platform
        </div>
      </div>
    </div>
  `,
  styles: [`
    .login-bg {
      min-height: 100vh;
      background: #0f172a;
      display: flex;
      align-items: center;
      justify-content: center;
      position: relative;
      overflow: hidden;
    }

    /* Gradient blobs */
    .blob {
      position: absolute;
      border-radius: 50%;
      filter: blur(80px);
      opacity: 0.18;
      animation: float 8s ease-in-out infinite;
    }
    .blob-1 { width: 400px; height: 400px; background: #4f46e5; top: -100px; left: -100px; }
    .blob-2 { width: 300px; height: 300px; background: #06b6d4; bottom: -80px; right: 10%; animation-delay: 3s; }
    .blob-3 { width: 250px; height: 250px; background: #8b5cf6; top: 40%; left: 60%; animation-delay: 5s; }
    @keyframes float {
      0%, 100% { transform: translateY(0); }
      50% { transform: translateY(-24px); }
    }

    .login-card {
      position: relative;
      z-index: 10;
      background: #1e293b;
      border: 1px solid #334155;
      border-radius: 20px;
      padding: 2.5rem;
      width: 100%;
      max-width: 440px;
      box-shadow: 0 25px 60px rgba(0,0,0,0.5);
    }

    .brand {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      margin-bottom: 1.75rem;
    }
    .logo-icon {
      width: 44px; height: 44px;
      border-radius: 10px;
      background: linear-gradient(135deg, #4f46e5, #06b6d4);
      display: flex; align-items: center; justify-content: center;
      font-weight: 800; font-size: 1.4rem; color: white;
      flex-shrink: 0;
    }
    .logo-text { font-size: 1.3rem; font-weight: 800; color: #f8fafc; letter-spacing: -0.02em; }
    .accent { color: #6366f1; }
    .logo-sub { font-size: 0.65rem; color: #64748b; line-height: 1; }

    .heading { font-size: 1.5rem; font-weight: 700; color: #f8fafc; margin: 0 0 0.25rem; }
    .subheading { font-size: 0.875rem; color: #64748b; margin: 0 0 1.5rem; }

    .error-banner {
      background: rgba(239,68,68,0.12);
      border: 1px solid rgba(239,68,68,0.3);
      color: #fca5a5;
      border-radius: 8px;
      padding: 0.75rem 1rem;
      font-size: 0.8rem;
      margin-bottom: 1rem;
      display: flex;
      gap: 0.5rem;
      align-items: flex-start;
    }

    .demo-hint {
      background: rgba(99,102,241,0.1);
      border: 1px solid rgba(99,102,241,0.3);
      color: #a5b4fc;
      border-radius: 8px;
      padding: 0.75rem 1rem;
      font-size: 0.78rem;
      margin-bottom: 1rem;
      line-height: 1.6;
    }
    .demo-hint code {
      background: rgba(99,102,241,0.2);
      padding: 0.1rem 0.35rem;
      border-radius: 4px;
      font-family: monospace;
      font-size: 0.8rem;
    }

    .field {
      margin-bottom: 1.1rem;
    }
    label {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 0.8rem;
      font-weight: 500;
      color: #94a3b8;
      margin-bottom: 0.4rem;
    }
    .forgot-link {
      background: none;
      border: none;
      color: #6366f1;
      font-size: 0.75rem;
      cursor: pointer;
      padding: 0;
      text-decoration: underline;
    }
    .forgot-link:hover { color: #818cf8; }

    input[type="email"],
    input[type="password"],
    input[type="text"] {
      width: 100%;
      background: #0f172a;
      border: 1px solid #334155;
      border-radius: 8px;
      padding: 0.6rem 0.9rem;
      color: #f8fafc;
      font-size: 0.9rem;
      outline: none;
      transition: border-color 0.2s, box-shadow 0.2s;
      box-sizing: border-box;
    }
    input:focus {
      border-color: #6366f1;
      box-shadow: 0 0 0 3px rgba(99,102,241,0.15);
    }
    input.invalid {
      border-color: #ef4444;
    }

    .pw-wrap {
      position: relative;
    }
    .pw-wrap input { padding-right: 2.5rem; }
    .eye-btn {
      position: absolute; right: 0.6rem; top: 50%;
      transform: translateY(-50%);
      background: none; border: none;
      cursor: pointer; font-size: 1rem; padding: 0;
    }

    .remember-row {
      margin-bottom: 1.25rem;
    }
    .checkbox-label {
      display: flex;
      align-items: center;
      gap: 0.5rem;
      font-size: 0.8rem;
      color: #64748b;
      cursor: pointer;
      justify-content: flex-start;
    }
    .checkbox-label input { width: auto; }

    .btn-login {
      width: 100%;
      padding: 0.75rem;
      background: linear-gradient(135deg, #4f46e5, #6366f1);
      border: none;
      border-radius: 10px;
      color: white;
      font-size: 0.95rem;
      font-weight: 600;
      cursor: pointer;
      transition: opacity 0.2s, transform 0.1s;
      display: flex;
      align-items: center;
      justify-content: center;
      min-height: 44px;
    }
    .btn-login:hover:not(:disabled) { opacity: 0.9; transform: translateY(-1px); }
    .btn-login:disabled { opacity: 0.5; cursor: not-allowed; }

    .btn-quick-demo {
      width: 100%;
      padding: 0.7rem;
      background: rgba(99, 102, 241, 0.12);
      border: 1px solid #6366f1;
      border-radius: 10px;
      color: #a5b4fc;
      font-size: 0.88rem;
      font-weight: 600;
      cursor: pointer;
      transition: all 0.2s;
    }
    .btn-quick-demo:hover {
      background: rgba(99, 102, 241, 0.25);
      color: #ffffff;
      border-color: #818cf8;
    }

    .spinner {
      width: 20px; height: 20px;
      border: 2px solid rgba(255,255,255,0.3);
      border-top-color: white;
      border-radius: 50%;
      animation: spin 0.6s linear infinite;
      display: inline-block;
    }
    @keyframes spin { to { transform: rotate(360deg); } }

    .footer-note {
      text-align: center;
      font-size: 0.7rem;
      color: #334155;
      margin-top: 1.5rem;
    }
  `]
})
export class LoginComponent {
  private auth = inject(AuthService);
  private router = inject(Router);

  email = '';
  password = '';
  rememberMe = false;
  emailTouched = false;
  pwTouched = false;

  error = signal<string>('');
  loading = signal(false);
  showPw = signal(false);
  showHint = signal(false);

  togglePw() { this.showPw.update(v => !v); }
  toggleHint() { this.showHint.update(v => !v); }

  onQuickDemo() {
    this.auth.quickDemoLogin();
  }

  onSubmit() {
    if (!this.email || !this.password) return;
    this.loading.set(true);
    this.error.set('');

    this.auth.login(this.email, this.password).subscribe(result => {
      this.loading.set(false);
      if (result.success) {
        this.router.navigate(['/']);
      } else {
        this.error.set(result.error ?? 'Login failed.');
      }
    });
  }
}
