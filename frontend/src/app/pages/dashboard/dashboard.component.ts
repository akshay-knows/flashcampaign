import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { CatalogApiService } from '../../core/services/catalog-api.service';

@Component({
  selector: 'fc-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css'
})
export class DashboardComponent implements OnInit {
  private readonly catalogApi = inject(CatalogApiService);
  loading = true;
  error = '';
  campaignCount = 0;
  activeCampaignCount = 0;
  offerCount = 0;

  ngOnInit(): void {
    forkJoin({
      campaigns: this.catalogApi.getCampaigns({ page: 0, size: 100 }),
      activeCampaigns: this.catalogApi.getCampaigns({ page: 0, size: 1, status: 'ACTIVE' }),
      offers: this.catalogApi.getOffers()
    }).subscribe({
      next: ({ campaigns, activeCampaigns, offers }) => {
        this.campaignCount = campaigns.totalElements;
        this.activeCampaignCount = activeCampaigns.totalElements;
        this.offerCount = offers.length;
        this.loading = false;
      },
      error: () => {
        this.error = 'The API Gateway is not reachable. Start the backend stack and refresh this page.';
        this.loading = false;
      }
    });
  }
}
