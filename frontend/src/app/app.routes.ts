import { Routes } from '@angular/router';
import { AppShellComponent } from './layout/app-shell.component';
import { DashboardComponent } from './pages/dashboard/dashboard.component';
import { CampaignsComponent } from './pages/campaigns/campaigns.component';
import { OffersComponent } from './pages/offers/offers.component';
import { PoliciesComponent } from './pages/policies/policies.component';
import { RedemptionsComponent } from './pages/redemptions/redemptions.component';
import { AnalyticsComponent } from './pages/analytics/analytics.component';

export const appRoutes: Routes = [{
  path: '',
  component: AppShellComponent,
  children: [
    { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
    { path: 'dashboard', component: DashboardComponent },
    { path: 'campaigns', component: CampaignsComponent },
    { path: 'offers', component: OffersComponent },
    { path: 'policies', component: PoliciesComponent },
    { path: 'redemptions', component: RedemptionsComponent },
    { path: 'analytics', component: AnalyticsComponent }
  ]
}, { path: '**', redirectTo: 'dashboard' }];
