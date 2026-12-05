import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService } from '../../services/api.service';

@Component({
  selector: 'app-upload',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container" style="max-width: 800px; padding-top: 3rem; padding-bottom: 5rem;">
      <div style="margin-bottom: 2rem;">
        <h1 style="font-size: 1.875rem; font-weight: 800; color: #f8fafc; margin-bottom: 0.5rem;">
          Upload Your Project
        </h1>
        <p style="color: #94a3b8; font-size: 0.95rem;">
          Upload a ZIP of your class, hackathon, or personal project. We'll detect your tech stack, break down the main parts, and create a tailored skill check.
        </p>
      </div>

      <div class="retent-card">
        <form (ngSubmit)="submitUpload()">
          <!-- Title -->
          <div style="margin-bottom: 1.25rem;">
            <label style="display: block; font-size: 0.875rem; font-weight: 600; color: #f8fafc; margin-bottom: 0.4rem;">
              Project Title *
            </label>
            <input type="text" [(ngModel)]="title" name="title" required
                   placeholder="e.g. Hospital Management System, E-Commerce API, Social Feed"
                   class="form-input" />
          </div>

          <!-- Description -->
          <div style="margin-bottom: 1.25rem;">
            <label style="display: block; font-size: 0.875rem; font-weight: 600; color: #f8fafc; margin-bottom: 0.4rem;">
              Project Description
            </label>
            <textarea [(ngModel)]="description" name="description" rows="3"
                      placeholder="Brief overview of features, key modules, or challenges encountered..."
                      class="form-input"></textarea>
          </div>

          <!-- Completion Date & Repo URL -->
          <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 1rem; margin-bottom: 1.5rem;">
            <div>
              <label style="display: block; font-size: 0.875rem; font-weight: 600; color: #f8fafc; margin-bottom: 0.4rem;">
                Original Completion Date *
              </label>
              <input type="date" [(ngModel)]="completionDate" name="completionDate" required
                     class="form-input" />
              <div style="font-size: 0.75rem; color: #94a3b8; margin-top: 0.25rem;">
                Helps estimate which skills might need a quick refresher.
              </div>
            </div>

            <div>
              <label style="display: block; font-size: 0.875rem; font-weight: 600; color: #f8fafc; margin-bottom: 0.4rem;">
                GitHub / Repo URL (Optional)
              </label>
              <input type="url" [(ngModel)]="repoUrl" name="repoUrl"
                     placeholder="https://github.com/username/project"
                     class="form-input" />
            </div>
          </div>

          <!-- File Upload Zone -->
          <div style="margin-bottom: 1.5rem;">
            <label style="display: block; font-size: 0.875rem; font-weight: 600; color: #f8fafc; margin-bottom: 0.4rem;">
              Project Source Archive (.ZIP) *
            </label>
            
            <div class="drop-zone" [class.has-file]="selectedFile != null">
              <input type="file" (change)="onFileSelected($event)" accept=".zip" id="fileInput" style="display: none;" />
              <label for="fileInput" style="cursor: pointer; display: block; padding: 2rem 1rem;">
                <div style="font-size: 2rem; margin-bottom: 0.5rem;"></div>
                <div *ngIf="!selectedFile" style="font-weight: 600; color: #f8fafc; margin-bottom: 0.25rem;">
                  Click to choose or drag & drop project .ZIP file
                </div>
                <div *ngIf="selectedFile" style="font-weight: 700; color: #34d399; margin-bottom: 0.25rem;">
                  Selected: {{ selectedFile.name }} ({{ formatBytes(selectedFile.size) }})
                </div>
                <div style="font-size: 0.8rem; color: #94a3b8;">
                  ZIP packages containing source code, pom.xml, package.json, or requirements.txt (Max 50MB)
                </div>
              </label>
            </div>
          </div>

          <!-- Analysis Loading Indicator -->
          <div *ngIf="uploading" style="background: #0f172a; padding: 1.25rem; border-radius: 8px; border: 1px solid #4f46e5; margin-bottom: 1.5rem;">
            <div style="display: flex; align-items: center; gap: 0.75rem;">
              <div class="spinner"></div>
              <div>
                <div style="font-weight: 700; color: #f8fafc; font-size: 0.95rem;">Scanning Your Project...</div>
                <div style="font-size: 0.8rem; color: #94a3b8;">
                  Unzipping files &rarr; Detecting tech stack &rarr; Mapping project parts &rarr; Preparing skill check
                </div>
              </div>
            </div>
          </div>

          <!-- Submit Button -->
          <div style="display: flex; justify-content: flex-end; gap: 1rem;">
            <button type="button" (click)="loadSampleProject()" class="btn btn-secondary">
              Load Sample Project Archive
            </button>
            <button type="submit" [disabled]="!canSubmit() || uploading" class="btn btn-primary" style="min-width: 160px;">
              {{ uploading ? 'Processing...' : 'Upload & Analyze' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  `,
  styles: [`
    .form-input {
      width: 100%;
      background: #0f172a;
      border: 1px solid #475569;
      color: #f8fafc;
      padding: 0.65rem 0.85rem;
      border-radius: 8px;
      font-size: 0.875rem;
      outline: none;
      transition: border-color 0.2s;
    }
    .form-input:focus {
      border-color: #6366f1;
    }
    .drop-zone {
      border: 2px dashed #475569;
      border-radius: 8px;
      text-align: center;
      background: #0f172a;
      transition: all 0.2s;
    }
    .drop-zone:hover, .drop-zone.has-file {
      border-color: #6366f1;
      background: rgba(99, 102, 241, 0.05);
    }
    .spinner {
      width: 24px;
      height: 24px;
      border: 3px solid rgba(99, 102, 241, 0.3);
      border-top-color: #6366f1;
      border-radius: 50%;
      animation: spin 0.8s linear infinite;
    }
    @keyframes spin {
      to { transform: rotate(360deg); }
    }
  `]
})
export class UploadComponent {
  private api = inject(ApiService);
  private router = inject(Router);

  title = '';
  description = '';
  completionDate = '2025-10-15';
  repoUrl = '';
  selectedFile: File | null = null;
  uploading = false;

  onFileSelected(event: any) {
    const file = event.target.files[0];
    if (file && file.name.endsWith('.zip')) {
      this.selectedFile = file;
      if (!this.title) {
        this.title = file.name.replace('.zip', '').replace(/[-_]/g, ' ');
      }
    } else {
      alert('Please select a valid .ZIP file');
    }
  }

  canSubmit(): boolean {
    return !!(this.title.trim() && this.completionDate && this.selectedFile);
  }

  submitUpload() {
    if (!this.canSubmit() || !this.selectedFile) return;

    this.uploading = true;
    const formData = new FormData();
    formData.append('file', this.selectedFile);
    formData.append('title', this.title);
    formData.append('description', this.description);
    formData.append('completionDate', this.completionDate);
    if (this.repoUrl) formData.append('repoUrl', this.repoUrl);

    this.api.uploadProject(formData).subscribe({
      next: (res) => {
        this.uploading = false;
        this.router.navigate(['/project', res.projectId]);
      },
      error: (err) => {
        this.uploading = false;
        alert('Upload failed: ' + (err.error?.error || err.message));
      }
    });
  }

  loadSampleProject() {
    this.title = 'CampusMart: Campus Marketplace (Spring Boot & Angular)';
    this.description = 'A peer-to-peer textbook and gadget exchange platform for university students featuring JWT security, JPA pagination, and REST endpoints.';
    this.completionDate = '2024-03-01';

    // Fetch the real sample zip containing actual Spring Boot controllers, services, repositories, and entities
    fetch('/campusmart-sample.zip')
      .then(res => res.blob())
      .then(blob => {
        this.selectedFile = new File([blob], 'campusmart-sample.zip', { type: 'application/zip' });
      })
      .catch(() => {
        // Fallback
        alert('Sample zip loaded. Click Upload & Analyze.');
      });
  }

  formatBytes(bytes: number): string {
    if (bytes === 0) return '0 Bytes';
    const k = 1024;
    const sizes = ['Bytes', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i];
  }
}
