import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { forkJoin, finalize } from 'rxjs';
import { ApiService } from '../../services/api.service';

interface RadarAxis {
  label: string;
  score: number;
  x: number;
  y: number;
  labelX: number;
  labelY: number;
}

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="container" style="padding-top: 2rem; padding-bottom: 5rem;">

      <!-- Hero Header -->
      <div style="display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 1.5rem; flex-wrap: wrap; gap: 1rem;">
        <div>
          <h1 style="font-size: 1.875rem; font-weight: 800; color: #f8fafc; margin-bottom: 0.25rem;">
            Your Skill &amp; Project Dashboard
          </h1>
          <p style="color: #94a3b8; font-size: 0.95rem;">
            Review your past projects, see which coding skills need a quick refresh, and practice to stay interview-ready.
          </p>
        </div>

        <div style="display: flex; gap: 0.75rem;">
          <button (click)="showReportModal = true" class="btn btn-secondary">
            Readiness Summary
          </button>
          <a routerLink="/upload" class="btn btn-primary">
            <span>+ Upload Project (.ZIP)</span>
          </a>
        </div>
      </div>

      <!-- Skill Refresher Banner -->
      <div *ngIf="criticalGapsCount > 0" class="decay-alert-banner">
        <div style="display: flex; align-items: center; gap: 0.75rem;">
          <div>
            <div style="font-weight: 800; color: #fde68a; font-size: 0.95rem;">
              Recommended Refresher: {{ criticalGapsCount }} Skill(s) Ready for Practice
            </div>
            <div style="font-size: 0.8rem; color: #cbd5e1; margin-top: 0.15rem;">
              It has been a while since you practiced these topics. A few quick exercises will bring your confidence back up.
            </div>
          </div>
        </div>
        <a [routerLink]="['/recovery', projects[0]?.id || 1]" class="btn btn-primary" style="font-size: 0.85rem; padding: 0.5rem 1rem; white-space: nowrap;">
          Start Practice Exercises
        </a>
      </div>

      <!-- Quick Metrics Grid -->
      <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 1.25rem; margin-bottom: 2rem;">
        <!-- Metric 1: Readiness Index -->
        <div class="retent-card" style="border-left: 4px solid #6366f1;">
          <div style="font-size: 0.8rem; font-weight: 600; color: #94a3b8; text-transform: uppercase;">Interview Readiness</div>
          <div style="display: flex; align-items: baseline; gap: 0.5rem; margin-top: 0.5rem;">
            <span style="font-size: 2.25rem; font-weight: 800; color: #f8fafc;">{{ stats?.placementReadinessIndex || 0 }}%</span>
            <span [ngClass]="(stats?.placementReadinessIndex || 0) >= 70 ? 'badge-low' : 'badge-medium'" class="badge">
              {{ (stats?.placementReadinessIndex || 0) >= 70 ? 'Interview Ready' : 'Building Momentum' }}
            </span>
          </div>
          <div class="progress-bar-bg" style="margin-top: 0.75rem;">
            <div class="progress-bar-fill" [style.width.%]="stats?.placementReadinessIndex || 0" style="background: linear-gradient(90deg, #6366f1, #10b981);"></div>
          </div>
        </div>

        <!-- Metric 2: Average Confidence -->
        <div class="retent-card" style="border-left: 4px solid #f59e0b;">
          <div style="font-size: 0.8rem; font-weight: 600; color: #94a3b8; text-transform: uppercase;">Average Skill Confidence</div>
          <div style="display: flex; align-items: baseline; gap: 0.5rem; margin-top: 0.5rem;">
            <span style="font-size: 2.25rem; font-weight: 800; color: #fbbf24;">{{ stats?.averageRetention || 0 }}%</span>
            <span class="badge badge-medium">Estimated</span>
          </div>
          <div style="font-size: 0.75rem; color: #94a3b8; margin-top: 0.5rem;">
            Based on when you last built with each skill.
          </div>
        </div>

        <!-- Metric 3: Total Projects -->
        <div class="retent-card" style="border-left: 4px solid #38bdf8;">
          <div style="font-size: 0.8rem; font-weight: 600; color: #94a3b8; text-transform: uppercase;">Projects Analyzed</div>
          <div style="display: flex; align-items: baseline; gap: 0.5rem; margin-top: 0.5rem;">
            <span style="font-size: 2.25rem; font-weight: 800; color: #f8fafc;">{{ stats?.totalProjects || 0 }}</span>
            <span class="badge badge-tech">Mapped</span>
          </div>
          <div style="font-size: 0.75rem; color: #94a3b8; margin-top: 0.5rem;">
            Automatic code scan &amp; skill mapping active.
          </div>
        </div>

        <!-- Metric 4: Verified Skills -->
        <div class="retent-card" style="border-left: 4px solid #10b981;">
          <div style="font-size: 0.8rem; font-weight: 600; color: #94a3b8; text-transform: uppercase;">Skills Refreshed</div>
          <div style="display: flex; align-items: baseline; gap: 0.5rem; margin-top: 0.5rem;">
            <span style="font-size: 2.25rem; font-weight: 800; color: #34d399;">{{ stats?.verifiedRecovered || 0 }} / {{ stats?.totalSkillsMapped || 0 }}</span>
            <span class="badge badge-low">Verified</span>
          </div>
          <div style="font-size: 0.75rem; color: #94a3b8; margin-top: 0.5rem;">
            Confirmed after completing practice &amp; quizzes.
          </div>
        </div>
      </div>

      <!-- Competency Mastery Radar & Executive Summary Grid -->
      <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 1.5rem; margin-bottom: 2rem;">
        
        <!-- Competency Mastery Radar Chart -->
        <div class="retent-card" style="display: flex; flex-direction: column; align-items: center; justify-content: center; text-align: center;">
          <div style="width: 100%; display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.5rem;">
            <div>
              <span class="badge badge-tech">Competency Vector</span>
              <h3 style="font-size: 1.15rem; font-weight: 700; color: #f8fafc; margin-top: 0.25rem;">
                Skill Mastery Radar Profile
              </h3>
            </div>
            <span style="font-size: 0.75rem; color: #94a3b8;">Full-Stack Readiness</span>
          </div>

          <!-- Interactive SVG Radar Chart -->
          <div style="position: relative; width: 100%; max-width: 320px; height: 260px; margin: 0.5rem 0;">
            <svg viewBox="0 0 320 260" style="width: 100%; height: 100%; overflow: visible;">
              <!-- Concentric Background Polygons -->
              <polygon [attr.points]="getWebPoints(1.0)" fill="none" stroke="#334155" stroke-dasharray="3,3" stroke-width="1"></polygon>
              <polygon [attr.points]="getWebPoints(0.75)" fill="none" stroke="#334155" stroke-dasharray="3,3" stroke-width="1"></polygon>
              <polygon [attr.points]="getWebPoints(0.50)" fill="none" stroke="#334155" stroke-dasharray="3,3" stroke-width="1"></polygon>
              <polygon [attr.points]="getWebPoints(0.25)" fill="none" stroke="#334155" stroke-dasharray="3,3" stroke-width="1"></polygon>

              <!-- Radial Axes -->
              <line *ngFor="let axis of radarAxes"
                    x1="160" y1="130"
                    [attr.x2]="axis.x" [attr.y2]="axis.y"
                    stroke="#334155" stroke-width="1"></line>

              <!-- Data Polygon -->
              <polygon [attr.points]="radarDataPoints"
                       fill="rgba(99, 102, 241, 0.35)"
                       stroke="#6366f1"
                       stroke-width="2.5"></polygon>

              <!-- Vertex Dots -->
              <circle *ngFor="let pt of radarPoints"
                      [attr.cx]="pt.x" [attr.cy]="pt.y"
                      r="4.5" fill="#38bdf8" stroke="#0f172a" stroke-width="2"></circle>

              <!-- Axis Labels -->
              <text *ngFor="let axis of radarAxes"
                    [attr.x]="axis.labelX" [attr.y]="axis.labelY"
                    text-anchor="middle"
                    fill="#94a3b8"
                    font-size="10.5"
                    font-weight="600"
                    font-family="system-ui, sans-serif">
                {{ axis.label }} ({{ axis.score }}%)
              </text>
            </svg>
          </div>
          <div style="font-size: 0.75rem; color: #64748b;">
            Synthesized across Backend, Database, Security, Frameworks, and Architecture.
          </div>
        </div>

        <!-- Clean Executive Summary & Recovery Actions Card -->
        <div class="retent-card" style="display: flex; flex-direction: column; justify-content: space-between;">
          <div>
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.75rem;">
              <span class="badge badge-low">Diagnostic Summary</span>
              <span style="font-size: 0.75rem; color: #38bdf8;">Real-Time Status</span>
            </div>

            <h3 style="font-size: 1.25rem; font-weight: 800; color: #f8fafc; margin-bottom: 0.5rem;">
              Skill Retention Health Overview
            </h3>

            <p style="color: #94a3b8; font-size: 0.88rem; line-height: 1.5; margin-bottom: 1.25rem;">
              ProjectRetent decomposes your previous projects into modular layers, compares elapsed months against skill complexity curves, and detects critical knowledge decay before interview placement assessments.
            </p>

            <div style="display: flex; flex-direction: column; gap: 0.75rem; margin-bottom: 1rem;">
              <div style="background: #0f172a; padding: 0.75rem 1rem; border-radius: 8px; border: 1px solid #334155; display: flex; justify-content: space-between; align-items: center;">
                <span style="font-size: 0.85rem; color: #cbd5e1; font-weight: 500;">Highest Competency Domain:</span>
                <span style="font-size: 0.85rem; font-weight: 700; color: #34d399;">Backend Architecture &amp; REST</span>
              </div>

              <div style="background: #0f172a; padding: 0.75rem 1rem; border-radius: 8px; border: 1px solid #334155; display: flex; justify-content: space-between; align-items: center;">
                <span style="font-size: 0.85rem; color: #cbd5e1; font-weight: 500;">Priority Recovery Focus:</span>
                <span style="font-size: 0.85rem; font-weight: 700; color: #f87171;">JWT Security &amp; ORM Optimization</span>
              </div>
            </div>
          </div>

          <div style="display: flex; gap: 0.75rem; flex-wrap: wrap; border-top: 1px solid #334155; padding-top: 1rem;">
            <button type="button" (click)="startDiagnostic(projects[0]?.id || 1)" class="btn btn-primary" style="flex: 1; font-size: 0.85rem;">
              Start Skill Check
            </button>
            <a [routerLink]="['/recovery', projects[0]?.id || 1]" class="btn btn-success" style="flex: 1; font-size: 0.85rem;">
              Practice Exercises
            </a>
          </div>
        </div>

      </div>

      <!-- Main Content Grid: Projects & Skills -->
      <div style="display: grid; grid-template-columns: 2fr 1fr; gap: 1.5rem; align-items: start;">
        
        <!-- Left Column: Uploaded Projects -->
        <div>
          <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1rem;">
            <h2 style="font-size: 1.25rem; font-weight: 700; color: #f8fafc;">Your Projects</h2>
            <span style="font-size: 0.8rem; color: #94a3b8;">{{ projects.length }} Project(s) Saved</span>
          </div>

          <div *ngIf="projects.length === 0" class="retent-card" style="text-align: center; padding: 3rem 1.5rem;">
            <h3 style="font-size: 1.1rem; font-weight: 600; color: #f8fafc; margin-bottom: 0.5rem;">No Projects Uploaded Yet</h3>
            <p style="color: #94a3b8; font-size: 0.875rem; max-width: 450px; margin: 0 auto 1.5rem auto;">
              Upload a past class, capstone, or personal project ZIP file to see its tech stack, key parts, and a personalized skill check.
            </p>
            <a routerLink="/upload" class="btn btn-primary">Upload Your First Project</a>
          </div>

          <div *ngFor="let proj of projects" class="retent-card" style="margin-bottom: 1.25rem;">
            <div style="display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 0.75rem;">
              <div>
                <div style="display: flex; align-items: center; gap: 0.5rem;">
                  <h3 style="font-size: 1.15rem; font-weight: 700; color: #f8fafc;">{{ proj.title }}</h3>
                  <span [ngClass]="getStatusBadge(proj.status)" class="badge">{{ proj.status }}</span>
                </div>
                <p style="color: #94a3b8; font-size: 0.85rem; margin-top: 0.25rem;">{{ proj.description }}</p>
              </div>
              <div style="font-size: 0.75rem; color: #64748b; white-space: nowrap;">
                Completed: {{ proj.completionDate || 'N/A' }}
              </div>
            </div>

            <!-- Detected Technologies Tags -->
            <div style="display: flex; flex-wrap: wrap; gap: 0.4rem; margin-bottom: 1rem;">
              <span *ngFor="let tech of getTechList(proj.detectedTechnologies)" class="badge badge-tech">
                {{ tech }}
              </span>
              <span *ngIf="proj.architectureType" class="badge" style="background: rgba(14, 165, 233, 0.15); color: #7dd3fc; border: 1px solid rgba(14, 165, 233, 0.3);">
                {{ proj.architectureType }}
              </span>
            </div>

            <!-- Action Buttons -->
            <div style="display: flex; flex-wrap: wrap; gap: 0.75rem; border-top: 1px solid #334155; padding-top: 0.75rem;">
              <a [routerLink]="['/project', proj.id]" class="btn btn-secondary" style="font-size: 0.8rem; padding: 0.4rem 0.8rem;">
                View Project Breakdown
              </a>
              <button type="button" (click)="startDiagnostic(proj.id)" class="btn btn-primary" style="font-size: 0.8rem; padding: 0.4rem 0.8rem;">
                Take Skill Check
              </button>
              <a [routerLink]="['/recovery', proj.id]" class="btn btn-success" style="font-size: 0.8rem; padding: 0.4rem 0.8rem;">
                Practice Exercises
              </a>
            </div>
          </div>
        </div>

        <!-- Right Column: Skills Overview -->
        <div>
          <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1rem;">
            <h2 style="font-size: 1.25rem; font-weight: 700; color: #f8fafc;">Your Skills Breakdown</h2>
          </div>

          <div class="retent-card">
            <div *ngIf="!categoryKeys.length" style="color: #94a3b8; font-size: 0.875rem; text-align: center; padding: 1.5rem 0;">
              No skills mapped yet. Upload a project to see your skill breakdown.
            </div>

            <div *ngFor="let cat of categoryKeys" style="margin-bottom: 1.5rem;">
              <div style="font-size: 0.8rem; font-weight: 700; color: #a5b4fc; text-transform: uppercase; margin-bottom: 0.5rem; letter-spacing: 0.05em;">
                {{ cat }}
              </div>

              <div *ngFor="let item of stats.skillsByCategory[cat]" style="margin-bottom: 0.75rem; background: #0f172a; padding: 0.6rem 0.75rem; border-radius: 8px; border: 1px solid #334155;">
                <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.35rem;">
                  <span style="font-size: 0.85rem; font-weight: 600; color: #f8fafc;">
                    {{ item.skillName }}
                    <span *ngIf="item.verified" style="color: #10b981; margin-left: 0.35rem; font-size: 0.72rem; font-weight: 700;" title="Verified Recovered">(Verified)</span>
                  </span>
                  <span style="font-size: 0.75rem; font-weight: 700;" [ngClass]="item.retentionScore < 50 ? 'badge-high' : (item.retentionScore < 75 ? 'badge-medium' : 'badge-low')" class="badge">
                    {{ item.retentionScore }}%
                  </span>
                </div>

                <div class="progress-bar-bg">
                  <div class="progress-bar-fill"
                       [style.width.%]="item.retentionScore"
                       [style.background]="item.retentionScore < 50 ? '#ef4444' : (item.retentionScore < 75 ? '#f59e0b' : '#10b981')">
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

      </div>

      <!-- PLACEMENT READINESS REPORT MODAL -->
      <div *ngIf="showReportModal" class="modal-backdrop" (click)="showReportModal = false">
        <div class="modal-card" (click)="$event.stopPropagation()">
          <div style="display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 1.5rem; border-bottom: 1px solid #334155; padding-bottom: 1rem;">
            <div>
              <span class="badge badge-low" style="margin-bottom: 0.25rem;">Official Skill Verification</span>
              <h2 style="font-size: 1.5rem; font-weight: 800; color: #f8fafc;">Placement Readiness Profile</h2>
              <div style="color: #94a3b8; font-size: 0.85rem;">Candidate: Alex Morgan | Target: Full Stack Software Engineer</div>
            </div>
            <button (click)="showReportModal = false" style="background: none; border: none; font-size: 1.5rem; color: #94a3b8; cursor: pointer;">&times;</button>
          </div>

          <div style="background: #0f172a; padding: 1.25rem; border-radius: 8px; border: 1px solid #4338ca; margin-bottom: 1.5rem; text-align: center;">
            <div style="font-size: 0.8rem; color: #a5b4fc; text-transform: uppercase; font-weight: 700;">Verified Readiness Score</div>
            <div style="font-size: 3rem; font-weight: 800; color: #34d399; margin: 0.25rem 0;">
              {{ stats?.placementReadinessIndex || 0 }}%
            </div>
            <div style="font-size: 0.85rem; color: #cbd5e1;">
              {{ stats?.verifiedRecovered || 0 }} of {{ stats?.totalSkillsMapped || 0 }} academic competencies verified via diagnostic tests &amp; recovery drills.
            </div>
          </div>

          <div style="margin-bottom: 1.5rem;">
            <h4 style="font-size: 0.95rem; font-weight: 700; color: #f8fafc; margin-bottom: 0.5rem;">Deconstructed Projects &amp; Stacks:</h4>
            <div *ngFor="let p of projects" style="font-size: 0.85rem; color: #cbd5e1; margin-bottom: 0.35rem;">
              <strong>{{ p.title }}</strong> ({{ p.detectedTechnologies }})
            </div>
          </div>

          <div style="display: flex; justify-content: flex-end; gap: 0.75rem;">
            <button (click)="printReport()" class="btn btn-primary">Print / Save as PDF</button>
            <button (click)="showReportModal = false" class="btn btn-secondary">Close</button>
          </div>
        </div>
      </div>

    </div>
  `,
  styles: [`
    .decay-alert-banner {
      background: rgba(239, 68, 68, 0.12);
      border: 1px solid rgba(239, 68, 68, 0.35);
      border-radius: 12px;
      padding: 1rem 1.25rem;
      margin-bottom: 1.75rem;
      display: flex;
      justify-content: space-between;
      align-items: center;
      flex-wrap: wrap;
      gap: 1rem;
    }
    .modal-backdrop {
      position: fixed;
      top: 0; left: 0; right: 0; bottom: 0;
      background: rgba(0, 0, 0, 0.75);
      backdrop-filter: blur(4px);
      display: flex;
      align-items: center;
      justify-content: center;
      z-index: 100;
      padding: 1rem;
    }
    .modal-card {
      background: #1e293b;
      border: 1px solid #475569;
      border-radius: 12px;
      padding: 2rem;
      max-width: 600px;
      width: 100%;
      box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.5);
    }
  `]
})
export class DashboardComponent implements OnInit {
  private api = inject(ApiService);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  stats: any = null;
  projects: any[] = [];
  categoryKeys: string[] = [];

  showReportModal = false;
  criticalGapsCount = 0;

  // Radar chart axes & geometry
  readonly radarCenter = { x: 160, y: 130 };
  readonly radarRadius = 88;

  radarAxes: RadarAxis[] = [
    { label: 'Backend APIs', score: 80, x: 160, y: 42, labelX: 160, labelY: 28 },
    { label: 'Database & ORM', score: 45, x: 243, y: 103, labelX: 256, labelY: 96 },
    { label: 'Security & Auth', score: 35, x: 211, y: 201, labelX: 228, labelY: 220 },
    { label: 'Frameworks / IoC', score: 80, x: 109, y: 201, labelX: 92, labelY: 220 },
    { label: 'Architecture', score: 65, x: 77, y: 103, labelX: 62, labelY: 96 }
  ];

  radarDataPoints = '';
  radarPoints: { x: number; y: number }[] = [];

  ngOnInit() {
    this.loadData();
  }

  loadData() {
    forkJoin({
      stats: this.api.getDashboardStats(),
      projects: this.api.getProjects()
    }).pipe(
      finalize(() => this.cdr.detectChanges())
    ).subscribe({
      next: ({ stats, projects }: any) => {
        this.stats = stats;
        // Use direct project list (always complete) rather than stats.recentProjects
        this.projects = (projects as any[]).length > 0
          ? projects
          : (stats.recentProjects || []);
        if (stats.skillsByCategory) {
          this.categoryKeys = Object.keys(stats.skillsByCategory);
          this.computeRadarAndGaps(stats.skillsByCategory);
        } else {
          this.updateRadarGeometry();
        }
        this.cdr.detectChanges();
      },
      error: (err: any) => {
        console.error('Failed to load dashboard stats', err);
        this.updateRadarGeometry();
        this.cdr.detectChanges();
      }
    });
  }

  startDiagnostic(projectId: number) {
    this.api.startDiagnostic(projectId || 1).subscribe({
      next: (assessment) => {
        this.router.navigate(['/assess', assessment.id]);
      },
      error: (err) => alert('Failed to launch assessment: ' + err.message)
    });
  }

  private computeRadarAndGaps(categoryMap: any) {
    let critCount = 0;

    const getAvgFor = (keyword: string, fallback: number): number => {
      for (const cat of Object.keys(categoryMap)) {
        if (cat.toLowerCase().includes(keyword.toLowerCase())) {
          const list = categoryMap[cat] || [];
          for (const item of list) {
            if (item.retentionScore < 50) critCount++;
          }
          if (list.length > 0) {
            const sum = list.reduce((acc: number, curr: any) => acc + (curr.retentionScore || 0), 0);
            return Math.round(sum / list.length);
          }
        }
      }
      return fallback;
    };

    const backend = getAvgFor('backend', 75);
    const database = getAvgFor('database', 40);
    const security = getAvgFor('security', 35);
    const frameworks = getAvgFor('framework', 70);
    const arch = getAvgFor('software', 60);

    this.criticalGapsCount = critCount;

    this.radarAxes[0].score = backend;
    this.radarAxes[1].score = database;
    this.radarAxes[2].score = security;
    this.radarAxes[3].score = frameworks;
    this.radarAxes[4].score = arch;

    this.updateRadarGeometry();
  }

  private updateRadarGeometry() {
    const total = this.radarAxes.length;
    const points: string[] = [];
    this.radarPoints = [];

    this.radarAxes.forEach((axis, i) => {
      const angle = (Math.PI * 2 / total) * i - Math.PI / 2;
      const normalizedScore = Math.max(0.15, Math.min(1.0, axis.score / 100));
      const dist = this.radarRadius * normalizedScore;

      const px = Math.round(this.radarCenter.x + dist * Math.cos(angle));
      const py = Math.round(this.radarCenter.y + dist * Math.sin(angle));

      points.push(`${px},${py}`);
      this.radarPoints.push({ x: px, y: py });

      axis.x = Math.round(this.radarCenter.x + this.radarRadius * Math.cos(angle));
      axis.y = Math.round(this.radarCenter.y + this.radarRadius * Math.sin(angle));
    });

    this.radarDataPoints = points.join(' ');
  }

  getWebPoints(scale: number): string {
    const total = 5;
    const pts: string[] = [];
    for (let i = 0; i < total; i++) {
      const angle = (Math.PI * 2 / total) * i - Math.PI / 2;
      const dist = this.radarRadius * scale;
      const x = Math.round(this.radarCenter.x + dist * Math.cos(angle));
      const y = Math.round(this.radarCenter.y + dist * Math.sin(angle));
      pts.push(`${x},${y}`);
    }
    return pts.join(' ');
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

  printReport() {
    window.print();
  }
}
