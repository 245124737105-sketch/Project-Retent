import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, CommonModule],
  template: `
    <header style="background: #1e293b; border-bottom: 1px solid #334155; padding: 1rem 0; position: sticky; top: 0; z-index: 50;">
      <div class="container" style="display: flex; align-items: center; justify-content: space-between;">
        <!-- Brand -->
        <div style="display: flex; align-items: center; gap: 0.75rem;">
          <div style="width: 36px; height: 36px; border-radius: 8px; background: linear-gradient(135deg, #4f46e5, #06b6d4); display: flex; align-items: center; justify-content: center; font-weight: 800; font-size: 1.2rem; color: white;">
            R
          </div>
          <div>
            <a routerLink="/" style="text-decoration: none; font-size: 1.25rem; font-weight: 800; color: #f8fafc; letter-spacing: -0.02em;">
              Project<span style="color: #6366f1;">Retent</span>
            </a>
            <div style="font-size: 0.7rem; color: #94a3b8; line-height: 1;">Skill Diagnosis &amp; Recovery Engine</div>
          </div>
        </div>

        <!-- Nav links (always visible when logged in) -->
        <nav *ngIf="user()" style="display: flex; align-items: center; gap: 1.5rem;">
          <a routerLink="/" routerLinkActive="active-nav" [routerLinkActiveOptions]="{exact: true}" class="nav-link">
            Dashboard
          </a>
          <a routerLink="/upload" routerLinkActive="active-nav" class="nav-link">
            + Ingest Project (ZIP)
          </a>
        </nav>

        <!-- User pill + Sign Out -->
        <div *ngIf="user(); else loginBtn" style="display: flex; align-items: center; gap: 0.75rem;">
          <div style="display: flex; align-items: center; gap: 0.75rem; background: #0f172a; padding: 0.4rem 0.8rem; border-radius: 9999px; border: 1px solid #334155;">
            <div style="width: 28px; height: 28px; border-radius: 50%; background: #4f46e5; display: flex; align-items: center; justify-content: center; font-weight: 700; font-size: 0.75rem; color: white;">
              {{ user()?.initials || 'AM' }}
            </div>
            <div style="text-align: left;">
              <div style="font-size: 0.8rem; font-weight: 600; color: #f8fafc; line-height: 1.2;">{{ user()?.name }}</div>
              <div style="font-size: 0.65rem; color: #38bdf8;">{{ user()?.targetRole }}</div>
            </div>
          </div>
          <button class="btn-signout" (click)="signOut()">Sign Out</button>
        </div>

        <ng-template #loginBtn>
          <a routerLink="/login" class="btn-login-pill">Sign In</a>
        </ng-template>
      </div>
    </header>
  `,
  styles: [`
    .nav-link {
      color: #94a3b8;
      text-decoration: none;
      font-size: 0.875rem;
      font-weight: 500;
      transition: color 0.2s;
    }
    .nav-link:hover, .active-nav {
      color: #6366f1;
      font-weight: 600;
    }
    .btn-signout {
      background: rgba(99,102,241,0.1);
      border: 1px solid rgba(99,102,241,0.3);
      color: #a5b4fc;
      padding: 0.35rem 0.8rem;
      border-radius: 8px;
      font-size: 0.78rem;
      cursor: pointer;
      transition: background 0.2s;
    }
    .btn-signout:hover {
      background: rgba(99,102,241,0.2);
      color: #818cf8;
    }
    .btn-login-pill {
      background: linear-gradient(135deg, #4f46e5, #6366f1);
      color: white;
      text-decoration: none;
      padding: 0.4rem 1rem;
      border-radius: 8px;
      font-size: 0.8rem;
      font-weight: 600;
      transition: opacity 0.2s;
    }
    .btn-login-pill:hover { opacity: 0.85; }
  `]
})
export class NavbarComponent {
  private auth = inject(AuthService);
  user = this.auth.currentUser;

  signOut() {
    this.auth.logout();
  }
}
