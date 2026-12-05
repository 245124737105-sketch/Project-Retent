import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { forkJoin, finalize } from 'rxjs';
import { ApiService, Project, ProjectModule, SkillGap } from '../../services/api.service';

@Component({
  selector: 'app-project-detail',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <div class="container" style="padding-top: 2rem; padding-bottom: 5rem;">
      <!-- Breadcrumb -->
      <div style="margin-bottom: 1.5rem; font-size: 0.85rem; color: #94a3b8;">
        <a routerLink="/" style="color: #6366f1; text-decoration: none;">Dashboard</a> / 
        <span>{{ project?.title || 'Project Details' }}</span>
      </div>

      <!-- Project Header Card -->
      <div class="retent-card" style="margin-bottom: 2rem;">
        <div style="display: flex; justify-content: space-between; align-items: flex-start; flex-wrap: wrap; gap: 1rem;">
          <div>
            <div style="display: flex; align-items: center; gap: 0.75rem; margin-bottom: 0.5rem;">
              <h1 style="font-size: 1.75rem; font-weight: 800; color: #f8fafc;">{{ project?.title }}</h1>
              <span [ngClass]="getStatusBadge(project?.status || '')" class="badge">{{ project?.status }}</span>
            </div>
            <p style="color: #94a3b8; font-size: 0.95rem; max-width: 700px;">
              {{ project?.description }}
            </p>
          </div>

          <!-- Actions -->
          <div style="display: flex; gap: 0.75rem; flex-wrap: wrap;">
            <button (click)="startDiagnostic()" class="btn btn-primary">
              Start Skill Check
            </button>
            <a [routerLink]="['/recovery', project?.id || projectId || 1]" class="btn btn-success">
              Practice Exercises
            </a>
          </div>
        </div>

        <!-- Meta tags -->
        <div style="display: flex; flex-wrap: wrap; gap: 0.5rem; margin-top: 1.25rem; padding-top: 1.25rem; border-top: 1px solid #334155;">
          <div style="display: flex; align-items: center; gap: 0.5rem; margin-right: 1.5rem;">
            <span style="font-size: 0.8rem; color: #64748b;">Architecture:</span>
            <span class="badge" style="background: rgba(14, 165, 233, 0.15); color: #7dd3fc; border: 1px solid rgba(14, 165, 233, 0.3);">
              {{ project?.architectureType || 'Decoupled Monolith' }}
            </span>
          </div>

          <div style="display: flex; align-items: center; gap: 0.5rem;">
            <span style="font-size: 0.8rem; color: #64748b;">Detected Stack:</span>
            <span *ngFor="let tech of getTechList(project?.detectedTechnologies || '')" class="badge badge-tech">
              {{ tech }}
            </span>
          </div>
        </div>
      </div>

      <!-- Two Column Layout: Modules Decomposed vs Skill Gaps -->
      <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 1.5rem;">
        
        <!-- Left: Project Parts & Sample Code -->
        <div>
          <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1rem;">
            <h2 style="font-size: 1.25rem; font-weight: 700; color: #f8fafc;">Project Breakdown ({{ modules.length }} Parts)</h2>
            <span style="font-size: 0.75rem; color: #38bdf8;">Detected Files &amp; Code</span>
          </div>

          <div *ngIf="loading" class="retent-card" style="text-align: center; color: #94a3b8; padding: 2.5rem 1.5rem;">
            <div class="spinner" style="margin: 0 auto 0.75rem auto;"></div>
            Loading project modules...
          </div>

          <div *ngIf="!loading && modules.length === 0" class="retent-card" style="text-align: center; color: #94a3b8; padding: 2.5rem 1.5rem;">
            <div style="font-size: 1.05rem; font-weight: 700; color: #f8fafc; margin-bottom: 0.4rem;">
              No source files found in this archive
            </div>
            <p style="font-size: 0.85rem; color: #94a3b8; max-width: 450px; margin: 0 auto 1.25rem auto;">
              This uploaded archive did not contain parsable code files. You can inspect the verified <strong>CampusMart eCommerce Portal</strong> with all 4 decomposed architectural layers!
            </p>
            <a routerLink="/project/1" class="btn btn-primary" style="font-size: 0.85rem;">
              Open Verified CampusMart Project (#1)
            </a>
          </div>

          <div *ngFor="let m of modules" class="retent-card" style="margin-bottom: 1.25rem;">
            <div style="display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 0.5rem;">
              <h3 style="font-size: 1rem; font-weight: 700; color: #f8fafc;">{{ m.name }}</h3>
              <span class="badge badge-tech">{{ m.moduleLayer }}</span>
            </div>
            <p style="font-size: 0.825rem; color: #94a3b8; margin-bottom: 0.75rem;">{{ m.description }}</p>

            <div *ngIf="m.keyFiles" style="background: #0f172a; padding: 0.4rem 0.6rem; border-radius: 6px; font-size: 0.75rem; color: #94a3b8; font-family: monospace; margin-bottom: 0.5rem; word-break: break-all;">
              <strong>Files:</strong> {{ m.keyFiles }}
            </div>

            <!-- Real Code Evidence extracted from student's ZIP -->
            <div *ngIf="m.codeEvidence" style="background: #090d16; border: 1px solid #334155; border-radius: 6px; padding: 0.6rem 0.8rem; margin-bottom: 0.75rem;">
              <div style="font-size: 0.7rem; color: #38bdf8; font-weight: 700; text-transform: uppercase; margin-bottom: 0.25rem;">
                Static Code Evidence Extracted:
              </div>
              <pre style="margin: 0; font-size: 0.75rem; color: #a5f3fc; font-family: 'JetBrains Mono', monospace; line-height: 1.4; overflow-x: auto;"><code>{{ m.codeEvidence }}</code></pre>
            </div>

            <!-- Linked Skills -->
            <div style="display: flex; flex-wrap: wrap; gap: 0.35rem;">
              <span *ngFor="let s of m.skills" class="badge" style="background: #1e293b; color: #c7d2fe; border: 1px solid #4338ca;">
                {{ s.name }}
              </span>
            </div>
          </div>
        </div>

        <!-- Right: Skills to Review -->
        <div>
          <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1rem;">
            <h2 style="font-size: 1.25rem; font-weight: 700; color: #f8fafc;">Skills to Review ({{ gaps.length }})</h2>
            <span style="font-size: 0.75rem; color: #fbbf24;">Based on Last Practiced</span>
          </div>

          <div *ngIf="gaps.length === 0" class="retent-card" style="text-align: center; color: #94a3b8; padding: 2rem;">
            No skills mapped yet. Start a skill check to see where you stand.
          </div>

          <div *ngFor="let g of gaps" class="retent-card" style="margin-bottom: 1rem; border-left: 4px solid;"
               [style.border-left-color]="g.gapSeverity === 'HIGH' ? '#ef4444' : (g.gapSeverity === 'MEDIUM' ? '#f59e0b' : '#10b981')">
            <div style="display: flex; justify-content: space-between; align-items: flex-start;">
              <div>
                <h4 style="font-size: 0.95rem; font-weight: 700; color: #f8fafc;">
                  {{ g.skill.name }}
                  <span *ngIf="g.verifiedRecovered" style="color: #10b981; font-size: 0.85rem; margin-left: 0.3rem;">Recovered</span>
                </h4>
                <div style="font-size: 0.75rem; color: #94a3b8; margin-top: 0.2rem;">
                  Category: {{ g.skill.category }} | Level: {{ g.skill.difficulty }}
                </div>
              </div>
              <span [ngClass]="getSeverityBadge(g.gapSeverity)" class="badge">{{ g.gapSeverity }} GAP</span>
            </div>

            <p style="font-size: 0.8rem; color: #cbd5e1; margin-top: 0.5rem; line-height: 1.4;">
              {{ g.diagnosisNotes }}
            </p>

            <div style="margin-top: 0.75rem;">
              <div style="display: flex; justify-content: space-between; font-size: 0.75rem; margin-bottom: 0.25rem;">
                <span style="color: #94a3b8;">Estimated Retention:</span>
                <span style="font-weight: 700; color: #f8fafc;">{{ g.retentionScore }}%</span>
              </div>
              <div class="progress-bar-bg">
                <div class="progress-bar-fill"
                     [style.width.%]="g.retentionScore"
                     [style.background]="g.retentionScore < 50 ? '#ef4444' : (g.retentionScore < 75 ? '#f59e0b' : '#10b981')">
                </div>
              </div>
            </div>
          </div>
        </div>

      </div>
    </div>
  `
})
export class ProjectDetailComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private api = inject(ApiService);
  private cdr = inject(ChangeDetectorRef);

  projectId = 1;
  project: Project | null = null;
  modules: ProjectModule[] = [];
  gaps: SkillGap[] = [];
  loading = true;

  ngOnInit() {
    this.route.params.subscribe(params => {
      const pId = +params['id'];
      this.projectId = (!pId || isNaN(pId)) ? 1 : pId;
      this.loadDetails();
    });
  }

  loadDetails() {
    this.loading = true;
    this.cdr.detectChanges();

    forkJoin({
      project: this.api.getProject(this.projectId),
      modules: this.api.getProjectModules(this.projectId),
      gaps: this.api.getProjectGaps(this.projectId)
    }).pipe(
      finalize(() => {
        this.loading = false;
        this.cdr.detectChanges();
      })
    ).subscribe({
      next: ({ project, modules, gaps }) => {
        this.project = project;
        this.modules = modules || [];
        this.gaps = gaps || [];
        this.loading = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        console.error(err);
        this.loading = false;
        if (this.projectId !== 1) {
          this.projectId = 1;
          this.loadDetails();
        } else {
          this.cdr.detectChanges();
        }
      }
    });
  }

  startDiagnostic() {
    this.api.startDiagnostic(this.projectId).subscribe({
      next: (assessment) => {
        this.router.navigate(['/assess', assessment.id]);
      },
      error: (err) => alert('Failed to launch assessment: ' + err.message)
    });
  }

  getTechList(techStr: string): string[] {
    if (!techStr) return [];
    return techStr.split(',').map(t => t.trim()).filter(Boolean);
  }

  getStatusBadge(status: string): string {
    switch (status) {
      case 'VERIFIED': return 'badge-low';
      case 'RECOVERING': return 'badge-medium';
      case 'DIAGNOSED': return 'badge-tech';
      default: return 'badge-secondary';
    }
  }

  getSeverityBadge(sev: string): string {
    switch (sev) {
      case 'HIGH': return 'badge-high';
      case 'MEDIUM': return 'badge-medium';
      default: return 'badge-low';
    }
  }
}

