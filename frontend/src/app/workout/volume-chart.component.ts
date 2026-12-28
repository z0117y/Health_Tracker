import { Component, ElementRef, Input, OnChanges, OnDestroy, ViewChild } from '@angular/core';
import { Chart, registerables } from 'chart.js';
import { ProgressPoint } from '../core/models/workout.model';

Chart.register(...registerables);

const dayText = (date: string) => new Date(date + 'T00:00').toLocaleDateString('en-GB', { day: 'numeric', month: 'short' });

// Line chart of the volume of each session with one exercise (UC3.6)
@Component({
  selector: 'app-volume-chart',
  standalone: true,
  template: `<div class="h-64"><canvas #canvas role="img" [attr.aria-label]="label + ' of each session, from oldest to newest'"></canvas></div>`
})
export class VolumeChartComponent implements OnChanges, OnDestroy {
  @Input({ required: true }) points: ProgressPoint[] = [];
  @Input({ required: true }) label = '';
  @ViewChild('canvas', { static: true }) canvas!: ElementRef<HTMLCanvasElement>;
  private chart?: Chart;

  ngOnChanges() {
    this.chart?.destroy();
    this.chart = new Chart(this.canvas.nativeElement, {
      type: 'line',
      data: {
        labels: this.points.map(p => dayText(p.sessionDate)),
        datasets: [{
          label: this.label, data: this.points.map(p => p.volume), borderColor: '#ea580c', backgroundColor: '#ea580c',
          borderWidth: 2, pointRadius: 4, pointHoverRadius: 6, pointBorderColor: '#ffffff', pointBorderWidth: 2
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        animation: false,
        scales: {
          x: { grid: { display: false } },
          y: { grace: '10%', grid: { color: '#e2e8f0' }, title: { display: true, text: this.label } }
        },
        plugins: { legend: { display: false } }
      }
    });
  }

  ngOnDestroy() { this.chart?.destroy(); }
}
