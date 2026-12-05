import { Routes } from '@angular/router';
import { DashboardComponent } from './components/dashboard/dashboard';
import { UploadComponent } from './components/upload/upload';
import { ProjectDetailComponent } from './components/project-detail/project-detail';
import { AssessmentComponent } from './components/assessment/assessment';
import { RecoveryComponent } from './components/recovery/recovery';
import { LoginComponent } from './components/login/login';
import { authGuard } from './guards/auth.guard';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: '', component: DashboardComponent, canActivate: [authGuard] },
  { path: 'upload', component: UploadComponent, canActivate: [authGuard] },
  { path: 'project/:id', component: ProjectDetailComponent, canActivate: [authGuard] },
  { path: 'assess/:id', component: AssessmentComponent, canActivate: [authGuard] },
  { path: 'recovery', redirectTo: 'recovery/1', pathMatch: 'full' },
  { path: 'recovery/:projectId', component: RecoveryComponent, canActivate: [authGuard] },
  { path: '**', redirectTo: 'login' }
];
