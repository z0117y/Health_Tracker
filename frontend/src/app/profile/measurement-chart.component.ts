import { Component, ElementRef, Input, OnChanges, OnDestroy, ViewChild } from '@angular/core';
import { Chart, registerables } from 'chart.js';
import { Measurement } from '../core/models/profile.model';

export type Metric = 'weightKg' | 'waistCm' | 'bodyFatPct';

Chart.register(...registerables);

const dayText = (time: number) => new Date(time).toLocaleDateString('en-GB', { day: 'numeric', month: 'short' });

// Line chart of one measurement over time (UC1.4)
@Component({
  selector: 'app-measurement-chart',
  standalone: true,
  template: `<div class="h-64"><canvas #canvas role="img" [attr.aria-label]="label + ' over time. The table below has the same values.'"></canvas></div>`
})
export class MeasurementChartComponent implements OnChanges, OnDestroy {
  @Input({ required: true }) measurements: Measurement[] = [];
  @Input({ required: true }) metric: Metric = 'weightKg';
  @Input({ required: true }) label = '';
  @ViewChild('canvas', { static: true }) canvas!: ElementRef<HTMLCanvasElement>;
  private chart?: Chart;

  ngOnChanges() {
    // A number axis, so a gap of 10 days looks wider than a gap of 1 day
    const points = this.measurements
      .filter(m => m[this.metric] != null)
      .map(m => ({ x: new Date(m.measuredOn + 'T00:00').getTime(), y: m[this.metric] as number }));

    this.chart?.destroy();
    this.chart = new Chart(this.canvas.nativeElement, {
      type: 'line',
      data: {
        datasets: [{
          label: this.label, data: points, borderColor: '#4f46e5', backgroundColor: '#4f46e5',
          borderWidth: 2, pointRadius: 4, pointHoverRadius: 6, pointBorderColor: '#ffffff', pointBorderWidth: 2
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        animation: false,
        interaction: { mode: 'nearest', axis: 'x', intersect: false },
        scales: {
          x: {
            type: 'linear', grid: { display: false },
            // Put the labels on the measured days, not at round numbers of milliseconds
            afterBuildTicks: axis => {
              const step = Math.ceil(points.length / 8);
              axis.ticks = points.filter((_, i) => (points.length - 1 - i) % step === 0).map(p => ({ value: p.x }));
            },
            ticks: { callback: value => dayText(Number(value)) }
          },
          y: { grace: '10%', grid: { color: '#e2e8f0' }, title: { display: true, text: this.label } }
        },
        plugins: {
          legend: { display: false },
          tooltip: { callbacks: { title: items => dayText(items[0].parsed.x) } }
        }
      }
    });
  }

  ngOnDestroy() { this.chart?.destroy(); }
}
